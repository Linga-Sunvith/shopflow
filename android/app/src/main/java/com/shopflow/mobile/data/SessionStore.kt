package com.shopflow.mobile.data
import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.google.gson.Gson
import com.shopflow.mobile.domain.Session
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.KeyStore
import java.time.Instant
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
@Singleton
class SessionStore @Inject constructor(@ApplicationContext context:Context) {
    private val prefs=context.getSharedPreferences("session_secure",Context.MODE_PRIVATE)
    private val gson=Gson()
    private val alias="shopflow_session_key"
    private fun key():SecretKey {
        val ks=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
        return (ks.getKey(alias,null) as? SecretKey)?:KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build())
        }.generateKey()
    }
    private fun load():Session?=runCatching {
        val blob=prefs.getString("blob",null)?:return@runCatching null
        val pieces=blob.split("."); val iv=Base64.decode(pieces[0],Base64.NO_WRAP)
        val cipher=Cipher.getInstance("AES/GCM/NoPadding").apply{init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,iv))}
        gson.fromJson(String(cipher.doFinal(Base64.decode(pieces[1],Base64.NO_WRAP)),Charsets.UTF_8),Session::class.java)
            .takeIf { Instant.parse(it.expiresAt).isAfter(Instant.now()) }
    }.getOrNull()
    private val mutable=MutableStateFlow(load())
    val session=mutable.asStateFlow()
    @Synchronized fun save(session:Session){
        val cipher=Cipher.getInstance("AES/GCM/NoPadding").apply{init(Cipher.ENCRYPT_MODE,key())}
        val blob=Base64.encodeToString(cipher.iv,Base64.NO_WRAP)+"."+Base64.encodeToString(cipher.doFinal(gson.toJson(session).toByteArray()),Base64.NO_WRAP)
        check(prefs.edit().putString("blob",blob).commit()){"Could not store session"}
        mutable.value=session
    }
    @Synchronized fun clear(expectedToken:String?=null){
        if(expectedToken!=null&&mutable.value?.token!=expectedToken)return
        prefs.edit().clear().apply(); mutable.value=null
    }
}
