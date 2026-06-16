# 🛡️ ScamShield India — IDIOT-PROOF SETUP
## First time using Android Studio? Follow EXACTLY. Every word matters.

---

## 🖥️ WHAT YOU NEED
- A Windows or Mac computer (Linux also works)
- An Android phone (Android 9 or newer — check Settings → About Phone → Android version)
- A USB cable that can transfer data (charging-only cables won't work)
- Internet connection

---

## STEP 1 — Install Android Studio

1. Open **Google Chrome** (or any browser)
2. Go to: **https://developer.android.com/studio**
3. Click the big **"Download Android Studio"** button
4. After it downloads, open the file and install it:
   - **Windows**: Double-click the `.exe` → click Next → Next → Install → Finish
   - **Mac**: Drag Android Studio into your Applications folder → open it
5. When Android Studio first opens, it shows a Setup Wizard:
   - Click **Next**
   - Choose **Standard** installation → Next
   - Accept all license agreements (click each one → Accept) → Finish
   - It will download things for ~10 minutes — let it finish
6. ✅ Done when you see the "Welcome to Android Studio" screen

---

## STEP 2 — Get Your FREE API Keys (takes 10 minutes)

You need 2 API keys. Both are free.

### KEY 1: Gemini AI (Google)
1. Go to: **https://aistudio.google.com**
2. Sign in with any Google account
3. Click **"Get API Key"** (top left)
4. Click **"Create API Key"**
5. Copy the key — it looks like: `AIzaSyABCDEFGHIJKLMNOPQRSTUVWXYZ123456`
6. **Save it in a Notepad file** — you'll paste it in Step 4

### KEY 2: Bhashini (Government of India — Free)
1. Go to: **https://bhashini.gov.in/ulca/user/register**
2. Fill in your name, email, and create a password → Register
3. Check your email and verify your account
4. Log in at bhashini.gov.in
5. Click your name (top right) → **My Profile** → **API Keys**
6. Click **"Generate New API Key"**
7. Copy BOTH the **User ID** and the **API Key**
8. **Save both in your Notepad file**

---

## STEP 3 — Open the Project

1. Open Android Studio
2. On the Welcome screen, click **"Open"**
3. Browse to the `ScamShield` folder (the one containing `settings.gradle.kts`)
4. Click **OK**
5. A message appears at the bottom: "Gradle sync in progress" — wait for it to finish
   - This takes 3–8 minutes the first time (it downloads libraries)
   - ✅ Done when you see "BUILD SUCCESSFUL" or the progress bar disappears
6. If you see a yellow bar saying "Android Gradle Plugin can be updated" → click **"Don't remind me"**

---

## STEP 4 — Paste Your API Keys

1. In Android Studio, look at the left panel (Project panel)
2. Click the arrow next to **app** → **build.gradle.kts**
3. Double-click **build.gradle.kts** to open it
4. Find these 3 lines (use Ctrl+F / Cmd+F to search for `BHASHINI`):

```
buildConfigField("String", "BHASHINI_USER_ID", "\"YOUR_BHASHINI_USER_ID\"")
buildConfigField("String", "BHASHINI_API_KEY", "\"YOUR_BHASHINI_API_KEY\"")
buildConfigField("String", "GEMINI_API_KEY",   "\"YOUR_GEMINI_API_KEY\"")
```

5. Replace the placeholder text. Example — if your keys are:
   - Bhashini User ID: `user_abc123`
   - Bhashini API Key: `ulca_xyz789`
   - Gemini Key: `AIzaSy...`

   Change the lines to:
```
buildConfigField("String", "BHASHINI_USER_ID", "\"user_abc123\"")
buildConfigField("String", "BHASHINI_API_KEY", "\"ulca_xyz789\"")
buildConfigField("String", "GEMINI_API_KEY",   "\"AIzaSy...\"")
```

   ⚠️ VERY IMPORTANT: Keep the `\"` before and after your key. Do NOT remove the backslashes.

6. Press **Ctrl+S** (Windows) or **Cmd+S** (Mac) to save
7. A bar appears at top: "Gradle files have changed" → click **"Sync Now"**
8. Wait for sync to finish

---

## STEP 5 — Set Up Your Android Phone

### Turn on Developer Mode:
1. On your phone: **Settings**
2. Scroll to **"About Phone"** (sometimes inside "General Management")
3. Find **"Build Number"**
4. Tap it **7 times in a row** quickly
5. It asks for your PIN → enter it
6. You see: **"You are now a developer!"** ✅

### Turn on USB Debugging:
1. Go back to **Settings**
2. You now see **"Developer Options"** (near the bottom)
3. Open **Developer Options**
4. Find **"USB Debugging"** → turn it ON
5. A popup warns you → tap **OK**

### Connect to Computer:
1. Plug phone into computer with USB cable
2. Phone shows popup: **"Allow USB Debugging?"** → tap **"Allow"**
3. If phone asks about USB connection type → choose **"File Transfer"** or **"MTP"**

### Verify it worked:
- In Android Studio, look at the toolbar at the top
- You should see your phone's name in the dropdown (e.g., "Samsung Galaxy A52")
- If it shows "No devices" → unplug and replug the USB cable

---

## STEP 6 — Run the App!

1. In Android Studio, click the **▶ (Play) button** — it's a green triangle in the top toolbar
   - Or press **Shift + F10** on keyboard
2. A window "Select Deployment Target" appears → your phone should be listed → click **OK**
3. Android Studio builds the app and installs it (~2 minutes)
4. The app opens automatically on your phone!

---

## STEP 7 — Grant Permissions on the Phone

The app shows a Permissions screen. You need to grant **all 7 permissions**. Here's exactly what to tap:

| Permission | Action |
|-----------|--------|
| Phone & Calls | Tap ALLOW |
| Microphone | Tap ALLOW |
| Send SMS | Tap ALLOW |
| Contacts | Tap ALLOW |
| Display Over Other Apps | Tap "Settings" button → find ScamShield → tap the toggle to turn it ON → press Back |
| Device Administrator | Tap "Settings" button → tap ACTIVATE at the bottom |
| Default Phone App | Tap "Settings" button → select ScamShield → tap SET AS DEFAULT |
| Notifications | Tap ALLOW |

After all 7 → tap **"Start Protection"** button ✅

---

## STEP 8 — Add Family Contact

1. Tap **"परिवार / Family"** in the bottom bar
2. Tap the **+** button (bottom right)
3. Enter family member's name and phone number
4. Tap **"जोड़ें / Add"**

This person will receive SMS alerts when a scam is detected.

---

## STEP 9 — Test It Works

1. Call your own phone from another number (unknown number)
2. In the call, say loudly: **"AnyDesk install karo"** or **"OTP batao"**
3. Within 1 second: a yellow warning banner should appear on screen
4. Within 15 seconds: a full red warning screen should appear
5. Tap **"This is Safe"** to dismiss (so the test doesn't lock your phone)

🎉 **If you saw the warning — ScamShield is working!**

---

## COMMON PROBLEMS & FIXES

**"Gradle sync failed" error:**
→ Check your internet connection
→ File menu → Invalidate Caches → click "Invalidate and Restart"
→ Wait for Android Studio to reopen, then try again

**"SDK not found" error:**
→ File → Project Structure → SDK Location
→ Click the folder icon and find your Android SDK folder
→ Windows: usually `C:\Users\YOUR_NAME\AppData\Local\Android\Sdk`
→ Mac: usually `/Users/YOUR_NAME/Library/Android/sdk`

**Phone not showing in device list:**
→ Unplug and replug the USB cable
→ On phone: pull down notification bar → tap USB notification → change to "File Transfer"
→ Reinstall phone USB driver (Windows only): Device Manager → Android phone → Update driver

**App crashes when opening:**
→ Check that you pasted the API keys correctly in Step 4
→ Make sure you kept the `\"` around the keys

**"INSTALL_FAILED_VERSION_DOWNGRADE" error:**
→ Uninstall any previous version of the app from your phone first
→ Settings → Apps → ScamShield → Uninstall

**Warning overlay not appearing during calls:**
→ Make sure you granted "Display Over Other Apps" permission (Step 7)
→ On Xiaomi phones: Settings → Privacy → Special App Access → Display over other apps → ScamShield → Allow

**ScamShield stops monitoring after some time (Xiaomi/Realme/Vivo phones):**
→ Settings → Apps → ScamShield → Battery → select "No Restrictions" or "No limits"
→ Settings → Apps → ScamShield → Auto-launch → Enable
→ This is a battery optimization issue on Chinese Android phones

---

## YOUR API KEY CHEAT SHEET

Print this page and fill in your keys:

```
BHASHINI USER ID:  _________________________________

BHASHINI API KEY:  _________________________________

GEMINI API KEY:    _________________________________
```

---

## EMERGENCY HELPLINE

If a scam call happens — call: **1930** (Cyber Crime Helpline — free, 24×7, Hindi & English)
Website: **cybercrime.gov.in**

---

*ScamShield India — Protecting Bharat's Elderly from Telephone Fraud*
