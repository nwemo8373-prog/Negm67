import * as admin from 'firebase-admin';
import { getFirestore } from 'firebase-admin/firestore';
import { HttpsError, onCall } from 'firebase-functions/v2/https';
import { onDocumentCreated, onDocumentWritten } from 'firebase-functions/v2/firestore';

admin.initializeApp();

const DATABASE_ID = 'ai-studio-android-najmstor-ad69cbed-9e0f-4b19-8ea0-7d968dd13bde';
const OWNER_EMAIL = 'tiknegm@gmail.com';
const ALLOWED_ROLES = new Set(['owner', 'admin', 'publisher', 'moderator', 'user']);

function db() {
  return getFirestore(admin.app(), DATABASE_ID);
}

/**
 * Assigns Firebase Custom Claims for store staff roles.
 * Only callable by the verified store owner (tiknegm@gmail.com) or an existing Owner claim.
 */
export const setStaffRoleClaim = onCall(async (request) => {
  const caller = request.auth;
  if (!caller) {
    throw new HttpsError('unauthenticated', 'Authentication required.');
  }
  const callerEmail = caller.token.email?.toLowerCase();
  const isOwnerCaller =
    (callerEmail === OWNER_EMAIL && caller.token.email_verified === true) ||
    caller.token.role === 'owner';

  if (!isOwnerCaller) {
    throw new HttpsError('permission-denied', 'Only the verified store owner can assign roles.');
  }

  const targetUid = String(request.data?.uid || '').trim();
  const role = String(request.data?.role || 'user').trim();
  if (!targetUid || !ALLOWED_ROLES.has(role)) {
    throw new HttpsError('invalid-argument', 'Valid uid and role are required.');
  }

  await admin.auth().setCustomUserClaims(targetUid, { role });
  await db().collection('staffRoles').doc(targetUid).set(
    {
      uid: targetUid,
      role,
      assignedBy: caller.uid,
      updatedAt: admin.firestore.FieldValue.serverTimestamp()
    },
    { merge: true }
  );
  await db().collection('users').doc(targetUid).set({ role }, { merge: true });

  return { ok: true, uid: targetUid, role };
});

/**
 * Dispatches FCM Rich Notifications with app icon imageUrl and deep-link appId payload
 * whenever a notification document is created in Firestore.
 */
export const dispatchRichPushNotification = onDocumentCreated(
  {
    document: 'notifications/{notifId}',
    database: DATABASE_ID
  },
  async (event) => {
    const data = event.data?.data();
    if (!data) return;

    const titleAr = String(data.titleAr || 'NAJM STORE');
    const bodyAr = String(data.bodyAr || '');
    const titleEn = String(data.titleEn || titleAr);
    const bodyEn = String(data.bodyEn || bodyAr);
    const notifType = String(data.type || 'new_app');
    const appId = data.appId ? String(data.appId) : '';
    let imageUrl = data.imageUrl ? String(data.imageUrl) : '';
    const targetAudience = String(data.targetAudience || 'all');
    const targetUid = data.targetUid ? String(data.targetUid) : '';

    // Enrich with target app icon if imageUrl wasn't passed explicitly
    if (!imageUrl && appId) {
      const appSnap = await db().collection('apps').doc(appId).get();
      if (appSnap.exists) {
        const appData = appSnap.data();
        imageUrl = String(appData?.iconUrl || appData?.bannerUrl || '');
      }
    }

    const deepLink = appId
      ? `najmstore://app/${appId}`
      : notifType === 'commercial_request'
      ? 'najmstore://app/__owner_dashboard__'
      : 'najmstore://app/__home__';

    const payloadBase: Omit<admin.messaging.Message, 'token' | 'topic'> = {
      notification: {
        title: titleAr,
        body: bodyAr,
        ...(imageUrl ? { imageUrl } : {})
      },
      data: {
        titleAr,
        titleEn,
        bodyAr,
        bodyEn,
        type: notifType,
        appId,
        imageUrl,
        deepLink
      },
      android: {
        priority: 'high',
        notification: {
          channelId:
            notifType === 'app_update'
              ? 'najm_updates'
              : notifType === 'commercial_request' || notifType === 'commercial_approved'
              ? 'najm_owner_alerts'
              : 'najm_new_apps',
          color: '#7C3AED',
          ...(imageUrl ? { imageUrl } : {})
        }
      }
    };

    if (targetAudience === 'user' && targetUid) {
      const userSnap = await db().collection('users').doc(targetUid).get();
      const token = userSnap.data()?.fcmToken;
      if (token) {
        await admin.messaging().send({ ...payloadBase, token });
      }
      return;
    }

    if (targetAudience === 'owners' || targetAudience === 'owner') {
      const ownerSnap = await db()
        .collection('users')
        .where('email', '==', OWNER_EMAIL)
        .limit(1)
        .get();
      const ownerToken = ownerSnap.docs[0]?.data()?.fcmToken;
      if (ownerToken) {
        await admin.messaging().send({ ...payloadBase, token: ownerToken });
      }
      await admin.messaging().send({ ...payloadBase, topic: 'najm_owner_alerts' });
      return;
    }

    await admin.messaging().send({
      ...payloadBase,
      topic: 'najm_store_updates'
    });
  }
);

/**
 * Recalculates app averageRating & reviewCount server-side when reviews change.
 */
export const recalculateAppRating = onDocumentWritten(
  {
    document: 'reviews/{reviewId}',
    database: DATABASE_ID
  },
  async (event) => {
    const afterData = event.data?.after.data();
    const beforeData = event.data?.before.data();
    const appId = String(afterData?.appId || beforeData?.appId || '').trim();
    if (!appId) return;

    const reviewsSnap = await db()
      .collection('reviews')
      .where('appId', '==', appId)
      .where('moderationStatus', '==', 'approved')
      .get();

    const count = reviewsSnap.size;
    const sum = reviewsSnap.docs.reduce((acc, doc) => acc + Number(doc.data().rating || 0), 0);
    const avg = count > 0 ? Number((sum / count).toFixed(2)) : 0;

    await db().collection('apps').doc(appId).set(
      {
        reviewCount: count,
        averageRating: avg
      },
      { merge: true }
    );
  }
);
