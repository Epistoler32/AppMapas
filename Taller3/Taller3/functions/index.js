const { onValueWritten } = require("firebase-functions/v2/database");
const admin = require("firebase-admin");

admin.initializeApp();

/**
 * Fires whenever a user's `available` field changes in Realtime Database.
 * If it flips to `true`, sends an FCM notification (with the uid in the data
 * payload) to every other user that has a registered FCM token.
 * Tapping the notification opens MainActivity which then navigates to the
 * real-time tracking screen for that user.
 */
exports.notifyAvailableUser = onValueWritten(
  { ref: "usuarios/{uid}/available", region: "us-central1" },
  async (event) => {
    const uid = event.params.uid;
    const before = event.data.before.val();
    const after = event.data.after.val();

    // Only act when the value changes TO true
    if (before === after || after !== true) return null;

    // Fetch the newly-available user's data
    const userSnap = await admin.database().ref(`usuarios/${uid}`).get();
    const userData = userSnap.val();
    if (!userData) return null;

    const userName = `${userData.nombre} ${userData.apellido}`.trim();

    // Collect FCM tokens from all OTHER users
    const usersSnap = await admin.database().ref("usuarios").get();
    const tokens = [];
    usersSnap.forEach((childSnap) => {
      const childUid = childSnap.key;
      const childData = childSnap.val();
      if (childUid !== uid && childData && childData.fcmToken) {
        tokens.push(childData.fcmToken);
      }
    });

    if (tokens.length === 0) {
      console.log("No FCM tokens found for other users.");
      return null;
    }

    // Build and send the multicast message.
    // `data.uid` is read by FcmMessaging.kt to launch the tracking screen.
    const message = {
      notification: {
        title: "Usuario disponible",
        body: `${userName} está disponible ahora`,
      },
      data: {
        uid: uid,
      },
      tokens: tokens,
    };

    const response = await admin.messaging().sendEachForMulticast(message);
    console.log(
      `Notifications sent: ${response.successCount} success, ${response.failureCount} failures`
    );

    // Log any failures for debugging
    response.responses.forEach((resp, idx) => {
      if (!resp.success) {
        console.error(`Token[${idx}] failed:`, resp.error);
      }
    });

    return null;
  }
);
