package com.mr10.catchit.data.remote

import com.mr10.catchit.domain.model.SmbFileItem
import jcifs.context.SingletonContext
import jcifs.smb.NtlmPasswordAuthenticator
import jcifs.smb.SmbFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Properties

class SmbRepository {

    suspend fun listFiles(url: String, user: String = "", pass: String = ""): List<SmbFileItem> = withContext(Dispatchers.IO) {
        try {
            val props = Properties()
            props.setProperty("jcifs.smb.client.enableSMB2", "true")
            props.setProperty("jcifs.smb.client.disableSMB1", "false")
            
            val auth = NtlmPasswordAuthenticator(null, user, pass)
            val baseContext = SingletonContext.getInstance().withCredentials(auth)
            val smbFile = SmbFile(url, baseContext)
            
            smbFile.listFiles().map {
                SmbFileItem(
                    name = it.name,
                    path = it.path,
                    isDirectory = it.isDirectory,
                    size = if (it.isDirectory) 0 else it.length()
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
}
