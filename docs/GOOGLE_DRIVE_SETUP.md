# Google Drive Setup Guide (Option 1: OAuth 2.0 Refresh Token)

BlissApex HRSP stores onboarding documents inside a **private Google Drive root folder** (`Restricted` access — never public links) using **Google Drive API v3** and OAuth 2.0 Refresh Token credentials.

This works with both standard `@gmail.com` Google Drives and Google Workspace accounts.

---

## Step 1: Create a Private Root Folder in Google Drive
1. Sign in to Google Drive using your company/HR Google account.
2. Create a folder named `BlissApex-HRSP-Documents` (leave sharing **Restricted**).
3. Open the folder and copy its **Folder ID** from the URL:
   `https://drive.google.com/drive/folders/<THIS_IS_YOUR_ROOT_FOLDER_ID>`

---

## Step 2: Create Google OAuth 2.0 Credentials
1. Open [Google Cloud Console](https://console.cloud.google.com/) and create/select a project.
2. Go to **APIs & Services → Library**, search for **Google Drive API**, and click **Enable**.
3. Go to **APIs & Services → OAuth consent screen**:
   - Choose **External** (or Internal for Workspace), enter app name `BlissApex HRSP`, and add your Google email under **Test users** (important while app is in Testing mode, or publish it to Production for long-lived refresh tokens!).
   - *Tip: Refresh tokens for apps in "Testing" mode expire after 7 days; publishing the OAuth consent screen (without verification needed for personal/internal single-account usage or keeping test user active) avoids 7-day expiry.*
4. Go to **APIs & Services → Credentials → + Create Credentials → OAuth client ID**:
   - Application type: **Web application**
   - Authorized redirect URIs: `https://developers.google.com/oauthplayground`
5. Copy the **Client ID** and **Client Secret**.

---

## Step 3: Generate Your Refresh Token (`drive.file` Scope)
1. Open [Google OAuth 2.0 Playground](https://developers.google.com/oauthplayground/).
2. Click the **Gear icon (Settings)** at top-right:
   - Check **Use your own OAuth credentials**
   - Paste your **OAuth Client ID** and **OAuth Client secret**.
3. In Step 1 (left panel), enter scope:
   `https://www.googleapis.com/auth/drive.file`
   *(or `https://www.googleapis.com/auth/drive` if accessing folders created outside the app)*
4. Click **Authorize APIs**, sign in with your company/HR Google account, and allow access.
5. In Step 2, click **Exchange authorization code for tokens** and copy the **Refresh token**.

---

## Step 4: Configure Environment Variables (Railway / Local)

Set these environment variables on **Railway → Backend Service → Variables** (never commit secrets to Git):

```text
GOOGLE_DRIVE_ENABLED=true
GOOGLE_DRIVE_CLIENT_ID=<your-client-id>
GOOGLE_DRIVE_CLIENT_SECRET=<your-client-secret>
GOOGLE_DRIVE_REFRESH_TOKEN=<your-refresh-token>
GOOGLE_DRIVE_ROOT_FOLDER_ID=<your-root-folder-id>
```

Optional (if additional HR/Super Admin Google accounts should also automatically get private `reader` access on uploaded Drive files):
```text
GOOGLE_DRIVE_SHARE_HR_EMAILS=hr@yourcompany.com,admin@yourcompany.com
```
