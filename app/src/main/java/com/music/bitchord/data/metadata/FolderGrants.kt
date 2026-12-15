package com.music.bitchord.data.metadata

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract

/**
 * As pastas que o usuario deu ao app, com direito de leitura e escrita.
 *
 * O direito vem de ACTION_OPEN_DOCUMENT_TREE e do
 * takePersistableUriPermission, e vale para a pasta e para tudo dentro dela,
 * inclusive depois de reiniciar o celular. E o unico caminho, no Android 11,
 * para escrever num arquivo que o app nao criou: um direito por arquivo
 * seria um pedido por arquivo, e a permissao de armazenamento nao resolve
 * isso desde o Android 10.
 *
 * Sem androidx.documentfile: o que ele faz e uma consulta ao
 * DocumentsContract, e nao vale uma dependencia nova.
 */
object FolderGrants {
    private const val PREF_NAME = "bitchord_folder_grants"
    private const val KEY = "trees"

    fun trees(context: Context): List<Uri> = prefs(context)
        .getStringSet(KEY, emptySet())
        .orEmpty()
        .map { Uri.parse(it) }

    /** Guarda a pasta e o direito. False quando o provedor nao deu escrita. */
    fun remember(context: Context, tree: Uri): Boolean {
        val kept = runCatching {
            context.contentResolver.takePersistableUriPermission(
                tree,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }.isSuccess
        // Sem o direito nao adianta guardar o endereco: a pasta seria uma
        // promessa que a proxima gravacao nao cumpre.
        if (!kept) return false
        val all = (trees(context) + tree).distinctBy { it.toString() }
        prefs(context).edit().putStringSet(KEY, all.map { it.toString() }.toSet()).apply()
        return true
    }

    /** A pasta concedida que contem [file], se alguma contem. */
    fun treeFor(context: Context, file: Uri): Uri? {
        val id = runCatching { DocumentsContract.getDocumentId(file) }.getOrNull() ?: return null
        return trees(context).firstOrNull { tree ->
            val treeId = runCatching { DocumentsContract.getTreeDocumentId(tree) }.getOrNull()
            treeId != null && id.startsWith("$treeId/")
        }
    }

    /**
     * O mesmo arquivo, endereçado pela pasta — e essa a forma que carrega o
     * direito de escrita.
     *
     * O ExternalStorageProvider nomeia o documento de uma pasta como
     * "<volume>:<caminho>", e o de um arquivo dentro dela e o mesmo id com o
     * caminho maior. Trocar o endereco e so isso; nenhum byte e copiado. Um
     * provedor que nao siga essa forma cai em null, e o arquivo segue para a
     * copia.
     */
    fun documentIn(context: Context, tree: Uri, file: Uri): Uri? {
        val id = runCatching { DocumentsContract.getDocumentId(file) }.getOrNull() ?: return null
        return runCatching { DocumentsContract.buildDocumentUriUsingTree(tree, id) }.getOrNull()
    }

    /** Se o provedor deixa escrever neste documento. */
    fun canWrite(context: Context, document: Uri): Boolean = try {
        context.contentResolver.query(
            document,
            arrayOf(DocumentsContract.Document.COLUMN_FLAGS),
            null,
            null,
            null,
        )?.use { cursor ->
            cursor.moveToFirst() &&
                (cursor.getInt(0) and DocumentsContract.Document.FLAG_SUPPORTS_WRITE) != 0
        } ?: false
    } catch (e: Exception) {
        false
    }

    private fun prefs(context: Context) = context.applicationContext
        .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
}
