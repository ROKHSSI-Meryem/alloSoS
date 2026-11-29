const { onCall, HttpsError } = require('firebase-functions/v2/https');
const { initializeApp } = require('firebase-admin/app');
const { getFirestore, Timestamp } = require('firebase-admin/firestore');
const { getAuth } = require('firebase-admin/auth');
const { getMessaging } = require('firebase-admin/messaging');

initializeApp();
const db = getFirestore();
const REGION = 'europe-west1';

function distanceKm(a, b) {
  const rad = v => v * Math.PI / 180;
  const dLat = rad(b.latitude - a.latitude);
  const dLon = rad(b.longitude - a.longitude);
  const x = Math.sin(dLat / 2) ** 2 + Math.cos(rad(a.latitude)) * Math.cos(rad(b.latitude)) * Math.sin(dLon / 2) ** 2;
  return 6371 * 2 * Math.atan2(Math.sqrt(x), Math.sqrt(1 - x));
}

exports.sendSafetyAlert = onCall({ region: REGION, timeoutSeconds: 30 }, async request => {
  if (!request.auth) throw new HttpsError('unauthenticated', 'Connexion requise.');
  const uid = request.auth.uid;
  const { latitude, longitude, timerId, reason } = request.data || {};
  if (!Number.isFinite(latitude) || !Number.isFinite(longitude) || Math.abs(latitude) > 90 || Math.abs(longitude) > 180) {
    throw new HttpsError('invalid-argument', 'Coordonnées GPS invalides.');
  }

  const activeTimerSnap = await db.collection('users').doc(uid).collection('activeSafetyTimers').doc('current').get();
  if (!activeTimerSnap.exists || activeTimerSnap.data()?.status !== 'active' || activeTimerSnap.data()?.timerId !== timerId) {
    throw new HttpsError('failed-precondition', 'Aucun minuteur de sécurité actif correspondant.');
  }
  const senderSnap = await db.collection('users').doc(uid).get();
  const sender = senderSnap.data() || {};
  const senderName = sender.displayName || sender.name || 'Un contact Allô SOS';
  const contactsSnap = await db.collection('users').doc(uid).collection('trustedContacts')
    .where('status', '==', 'accepted').get();

  const messages = [];
  const alertLocation = { latitude, longitude };
  for (const relation of contactsSnap.docs) {
    const contactUid = relation.id;
    const relationData = relation.data();
    if (relationData.receiveSafetyAlerts !== true) continue;
    // The recipient must also have explicitly accepted this sender.
    const reciprocal = await db.collection('users').doc(contactUid).collection('trustedBy').doc(uid).get();
    if (!reciprocal.exists || reciprocal.data()?.status !== 'accepted' || reciprocal.data()?.receiveSafetyAlerts !== true) continue;

    const contactSnap = await db.collection('users').doc(contactUid).get();
    const contact = contactSnap.data() || {};
    const tokens = Array.isArray(contact.fcmTokens) ? contact.fcmTokens : [];
    if (!tokens.length) continue;

    // If the recipient explicitly shares a recent location, prioritize nearby contacts (50 km).
    // If they have not enabled location sharing, do not collect or infer their location; still notify the mutually trusted contact.
    const shared = contact.shareLocationWithTrustedContacts === true ? contact.lastLocation : null;
    if (shared && Number.isFinite(shared.latitude) && Number.isFinite(shared.longitude)) {
      const updated = shared.updatedAt?.toDate ? shared.updatedAt.toDate().getTime() : 0;
      const fresh = updated && (Date.now() - updated < 24 * 60 * 60 * 1000);
      if (fresh && distanceKm(alertLocation, shared) > 50) continue;
    }
    for (const token of tokens) {
      messages.push({ token, contactUid, relationData });
    }
  }

  // Add nearby users who explicitly enabled the rescue mode. Their GPS must be fresh.
  const nearbySnap = await db.collection('users').where('availableForRescue', '==', true).get();
  const recipientUids = new Set(messages.map(x => x.contactUid));
  for (const profileDoc of nearbySnap.docs) {
    if (profileDoc.id === uid) continue;
    const profile = profileDoc.data() || {};
    const shared = profile.lastLocation;
    if (!shared || !Number.isFinite(shared.latitude) || !Number.isFinite(shared.longitude)) continue;
    const updated = shared.updatedAt?.toDate ? shared.updatedAt.toDate().getTime() : 0;
    if (!updated || Date.now() - updated > 15 * 60 * 1000) continue;
    if (distanceKm(alertLocation, shared) > 10) continue;
    const tokens = Array.isArray(profile.fcmTokens) ? profile.fcmTokens : [];
    if (!tokens.length) continue;
    recipientUids.add(profileDoc.id);
    for (const token of tokens) if (!messages.some(m => m.token === token)) messages.push({ token, contactUid: profileDoc.id, relationData: { nearbyRescue: true } });
  }
  const incidentRef = db.collection('emergencyAlerts').doc();
  const alertId = incidentRef.id;
  await incidentRef.set({
    senderUid: uid, senderName, latitude, longitude, reason: reason || 'Alerte minuteur',
    status: 'active', recipientUids: Array.from(recipientUids), createdAt: Timestamp.now(), source: 'safety_timer'
  });

  if (!messages.length) {
    await db.collection('users').doc(uid).collection('safetyAlerts').add({
      timerId: timerId || null, reason: reason || 'No safety confirmation', location: alertLocation,
      status: 'no-consenting-recipients-with-fcm-token', createdAt: Timestamp.now()
    });
    return { sent: 0, alertId, message: 'Aucun contact mutuellement autorisé ou secouriste proche avec notifications actives.' };
  }

  let sent = 0;
  const chunks = [];
  for (let i = 0; i < messages.length; i += 500) chunks.push(messages.slice(i, i + 500));
  for (const chunk of chunks) {
    const response = await getMessaging().sendEachForMulticast({
      tokens: chunk.map(x => x.token),
      data: {
        type: 'SAFETY_ALERT', senderUid: uid, senderName,
        title: `Alerte Allô SOS — ${senderName}`,
        body: 'Votre contact n’a pas confirmé sa sécurité. Consultez sa position.',
        latitude: String(latitude), longitude: String(longitude),
        mapsUrl: `https://www.google.com/maps?q=${latitude},${longitude}`,
        reason: String(reason || 'No safety confirmation').slice(0, 180),
        timerId: String(timerId || ''), alertId
      },
      android: { priority: 'high', ttl: 24 * 60 * 60 * 1000 }
    });
    sent += response.successCount;
  }

  await db.collection('users').doc(uid).collection('safetyAlerts').add({
    timerId: timerId || null, alertId, reason: reason || 'No safety confirmation', location: alertLocation,
    status: 'sent', recipientCount: sent, createdAt: Timestamp.now()
  });
  await db.collection('users').doc(uid).collection('activeSafetyTimers').doc('current').update({ status: 'alerted', alertedAt: Timestamp.now() });
  return { sent, alertId, message: `Alerte envoyée à ${sent} appareil(s) autorisé(s).` };
});

exports.sendEmergencyAlert = onCall({ region: REGION, timeoutSeconds: 30 }, async request => {
  if (!request.auth) throw new HttpsError('unauthenticated', 'Connexion requise.');
  const uid = request.auth.uid;
  const { latitude, longitude, reason } = request.data || {};
  if (!Number.isFinite(latitude) || !Number.isFinite(longitude) || Math.abs(latitude) > 90 || Math.abs(longitude) > 180) {
    throw new HttpsError('invalid-argument', 'Coordonnées GPS invalides.');
  }
  const senderSnap = await db.collection('users').doc(uid).get();
  const senderName = senderSnap.data()?.displayName || senderSnap.data()?.name || 'Utilisateur Allô SOS';
  const point = { latitude, longitude };
  const candidates = await db.collection('users').where('availableForRescue', '==', true).get();
  const recipients = [];
  const tokens = [];
  for (const doc of candidates.docs) {
    if (doc.id === uid) continue;
    const profile = doc.data() || {};
    const loc = profile.lastLocation;
    if (!loc || !Number.isFinite(loc.latitude) || !Number.isFinite(loc.longitude)) continue;
    const updated = loc.updatedAt?.toDate ? loc.updatedAt.toDate().getTime() : 0;
    if (!updated || Date.now() - updated > 15 * 60 * 1000 || distanceKm(point, loc) > 10) continue;
    const deviceTokens = Array.isArray(profile.fcmTokens) ? profile.fcmTokens : [];
    if (!deviceTokens.length) continue;
    recipients.push(doc.id);
    for (const token of deviceTokens) if (!tokens.includes(token)) tokens.push(token);
  }
  const incidentRef = db.collection('emergencyAlerts').doc();
  await incidentRef.set({
    senderUid: uid, senderName, latitude, longitude, reason: reason || 'SOS manuel',
    status: 'active', recipientUids: recipients, createdAt: Timestamp.now(), source: 'manual_sos'
  });
  let sent = 0;
  for (let i = 0; i < tokens.length; i += 500) {
    const result = await getMessaging().sendEachForMulticast({
      tokens: tokens.slice(i, i + 500),
      data: {
        type: 'NEARBY_SOS', alertId: incidentRef.id, senderUid: uid, senderName,
        title: `🆘 SOS à proximité — ${senderName}`,
        body: 'Une personne proche a besoin d’aide. Ouvrez Allô SOS pour voir sa position.',
        latitude: String(latitude), longitude: String(longitude)
      },
      android: { priority: 'high', ttl: 30 * 60 * 1000 }
    });
    sent += result.successCount;
  }
  await incidentRef.update({ notificationCount: sent });
  await db.collection('users').doc(uid).collection('safetyAlerts').add({
    alertId: incidentRef.id, reason: reason || 'SOS manuel', location: point,
    status: sent ? 'sent' : 'no-nearby-rescuers', recipientCount: sent, createdAt: Timestamp.now()
  });
  return { alertId: incidentRef.id, sent, nearbyUsers: recipients.length };
});

exports.joinEmergency = onCall({ region: REGION }, async request => {
  if (!request.auth) throw new HttpsError('unauthenticated', 'Connexion requise.');
  const uid = request.auth.uid;
  const alertId = String(request.data?.alertId || '').trim();
  if (!alertId) throw new HttpsError('invalid-argument', 'Alerte invalide.');
  const ref = db.collection('emergencyAlerts').doc(alertId);
  const snap = await ref.get();
  if (!snap.exists || snap.data()?.status !== 'active') throw new HttpsError('not-found', 'Cette alerte n’est plus active.');
  if (!(snap.data()?.recipientUids || []).includes(uid)) throw new HttpsError('permission-denied', 'Vous n’êtes pas autorisé à rejoindre cette intervention.');
  const profile = await db.collection('users').doc(uid).get();
  await ref.collection('responders').doc(uid).set({
    uid, name: profile.data()?.displayName || 'Secouriste Allô SOS', joinedAt: Timestamp.now(), status: 'on_the_way'
  }, { merge: true });
  return { joined: true };
});

exports.closeEmergencyAlert = onCall({ region: REGION }, async request => {
  if (!request.auth) throw new HttpsError('unauthenticated', 'Connexion requise.');
  const alertId = String(request.data?.alertId || '').trim();
  const ref = db.collection('emergencyAlerts').doc(alertId);
  const snap = await ref.get();
  if (!snap.exists) throw new HttpsError('not-found', 'Alerte introuvable.');
  if (snap.data()?.senderUid !== request.auth.uid) throw new HttpsError('permission-denied', 'Seule la personne qui a lancé le SOS peut clôturer l’alerte.');
  await ref.update({ status: 'closed', closedAt: Timestamp.now() });
  return { closed: true };
});

exports.inviteTrustedContact = onCall({ region: REGION }, async request => {
  if (!request.auth) throw new HttpsError('unauthenticated', 'Connexion requise.');
  const senderUid = request.auth.uid;
  const contactUid = String(request.data?.contactUid || '').trim();
  if (!contactUid || contactUid === senderUid) throw new HttpsError('invalid-argument', 'Identifiant de contact invalide.');
  let target;
  try { target = await getAuth().getUser(contactUid); }
  catch (_) { throw new HttpsError('not-found', 'Aucun compte Allô SOS ne correspond à cet identifiant.'); }
  const senderSnap = await db.collection('users').doc(senderUid).get();
  const sender = senderSnap.data() || {};
  await db.collection('users').doc(contactUid).collection('incomingInvites').doc(senderUid).set({
    senderUid,
    senderName: sender.displayName || sender.name || 'Utilisateur Allô SOS',
    status: 'pending',
    createdAt: Timestamp.now()
  });
  const tokens = Array.isArray(target.customClaims?.fcmTokens) ? target.customClaims.fcmTokens : [];
  const profile = await db.collection('users').doc(contactUid).get();
  const fcmTokens = Array.isArray(profile.data()?.fcmTokens) ? profile.data().fcmTokens : tokens;
  if (fcmTokens.length) {
    await getMessaging().sendEachForMulticast({
      tokens: fcmTokens.slice(0, 500),
      notification: { title: 'Invitation Allô SOS', body: `${sender.displayName || 'Un utilisateur'} souhaite vous ajouter comme contact de confiance.` },
      data: { type: 'TRUST_INVITE', senderUid }
    });
  }
  return { invited: true };
});

exports.acceptTrustedContactInvite = onCall({ region: REGION }, async request => {
  if (!request.auth) throw new HttpsError('unauthenticated', 'Connexion requise.');
  const recipientUid = request.auth.uid;
  const senderUid = String(request.data?.senderUid || '').trim();
  if (!senderUid || senderUid === recipientUid) throw new HttpsError('invalid-argument', 'Invitation invalide.');
  const inviteRef = db.collection('users').doc(recipientUid).collection('incomingInvites').doc(senderUid);
  const invite = await inviteRef.get();
  if (!invite.exists || invite.data()?.status !== 'pending') throw new HttpsError('not-found', 'Invitation absente ou déjà traitée.');
  const senderSnap = await db.collection('users').doc(senderUid).get();
  const sender = senderSnap.data() || {};
  const recipientSnap = await db.collection('users').doc(recipientUid).get();
  const recipient = recipientSnap.data() || {};
  const batch = db.batch();
  batch.set(db.collection('users').doc(senderUid).collection('trustedContacts').doc(recipientUid), {
    status: 'accepted', receiveSafetyAlerts: true,
    contactName: recipient.displayName || recipient.name || 'Contact Allô SOS',
    acceptedAt: Timestamp.now()
  });
  batch.set(db.collection('users').doc(recipientUid).collection('trustedBy').doc(senderUid), {
    status: 'accepted', receiveSafetyAlerts: true,
    displayName: sender.displayName || sender.name || 'Contact Allô SOS',
    acceptedAt: Timestamp.now()
  });
  batch.update(inviteRef, { status: 'accepted', acceptedAt: Timestamp.now() });
  await batch.commit();
  return { accepted: true };
});


exports.revokeTrustedContact = onCall({ region: REGION }, async request => {
  if (!request.auth) throw new HttpsError('unauthenticated', 'Connexion requise.');
  const uid = request.auth.uid;
  const otherUid = String(request.data?.otherUid || '').trim();
  if (!otherUid || otherUid === uid) throw new HttpsError('invalid-argument', 'Contact invalide.');
  const batch = db.batch();
  batch.delete(db.collection('users').doc(uid).collection('trustedContacts').doc(otherUid));
  batch.delete(db.collection('users').doc(otherUid).collection('trustedBy').doc(uid));
  batch.delete(db.collection('users').doc(uid).collection('trustedBy').doc(otherUid));
  batch.delete(db.collection('users').doc(otherUid).collection('trustedContacts').doc(uid));
  await batch.commit();
  return { revoked: true };
});
