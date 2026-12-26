package com.veruxen.passman.app.data.auth

import android.app.Activity
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.common.api.Scope

/**
 * Google サインインと Drive スコープ認可のヘルパー.
 *
 * - サインイン: Credential Manager (GoogleIdOption) を使う.
 *   要 Google Cloud の Web client ID (プレースホルダを差し替える).
 * - Drive アクセストークン: play-services-auth の AuthorizationClient で
 *   drive.file スコープを認可する. 結果は ActivityResult で返るため
 *   UI 側で rememberLauncherForActivityResult に繋ぐ.
 */
object GoogleAuth {
    const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"

    // TODO: Google Cloud Console の OAuth 2.0 クライアント ID (Web 向け) に差し替える
    const val WEB_CLIENT_ID = "REPLACE_ME.apps.googleusercontent.com"

    fun buildDriveAuthorizationRequest(): AuthorizationRequest =
        AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(DRIVE_FILE_SCOPE)))
            .build()

    fun authorizationClient(activity: Activity) =
        com.google.android.gms.auth.api.identity.Identity.getAuthorizationClient(activity)
}
