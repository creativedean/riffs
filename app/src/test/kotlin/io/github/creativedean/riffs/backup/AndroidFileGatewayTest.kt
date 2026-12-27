// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.backup

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowContentResolver
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.OutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [GATEWAY_TEST_SDK])
class AndroidFileGatewayTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun a_failed_temporary_write_leaves_the_destination_untouched() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resolver = shadowOf(context.contentResolver)
        var destinationOpened = false
        resolver.registerOutputStreamSupplier(DESTINATION) {
            destinationOpened = true
            ByteArrayOutputStream()
        }
        val gateway = AndroidFileGateway(context, temporaryFolder.root) { _, _ -> throw IOException("cache full") }

        val outcome = gateway.write(LOCATION, BYTES)

        assertThat(outcome).isEqualTo(WriteOutcome.Failed(destinationTouched = false))
        assertThat(destinationOpened).isFalse()
        assertThat(deletedUris(resolver)).doesNotContain(DESTINATION)
        assertThat(temporaryFolder.root.listFiles().orEmpty()).isEmpty()
    }

    @Test
    fun a_failed_temporary_write_from_a_revoked_permission_reports_the_destination_untouched() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resolver = shadowOf(context.contentResolver)
        val gateway =
            AndroidFileGateway(context, temporaryFolder.root) { _, _ ->
                throw SecurityException("revoked")
            }

        val outcome = gateway.write(LOCATION, BYTES)

        assertThat(outcome).isEqualTo(WriteOutcome.Failed(destinationTouched = false))
        assertThat(deletedUris(resolver)).doesNotContain(DESTINATION)
        assertThat(temporaryFolder.root.listFiles().orEmpty()).isEmpty()
    }

    @Test
    fun a_revoked_permission_copying_the_temporary_file_reports_the_destination_touched() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resolver = shadowOf(context.contentResolver)
        resolver.registerOutputStreamSupplier(DESTINATION) { FailingOutputStream(SecurityException("revoked")) }
        val gateway = AndroidFileGateway(context, temporaryFolder.root)

        val outcome = gateway.write(LOCATION, BYTES)

        assertThat(outcome).isEqualTo(WriteOutcome.Failed(destinationTouched = true))
        assertThat(deletedUris(resolver)).doesNotContain(DESTINATION)
        assertThat(temporaryFolder.root.listFiles().orEmpty()).isEmpty()
    }

    @Test
    fun a_revoked_permission_opening_the_destination_preserves_the_existing_backup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resolver = shadowOf(context.contentResolver)
        resolver.registerOutputStreamSupplier(DESTINATION) { throw SecurityException("revoked") }
        val gateway = AndroidFileGateway(context, temporaryFolder.root)

        val outcome = gateway.write(LOCATION, BYTES)

        assertThat(outcome).isEqualTo(WriteOutcome.Failed(destinationTouched = false))
        assertThat(deletedUris(resolver)).doesNotContain(DESTINATION)
        assertThat(temporaryFolder.root.listFiles().orEmpty()).isEmpty()
    }

    @Test
    fun a_security_exception_opening_the_direct_destination_reports_it_untouched() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resolver = shadowOf(context.contentResolver)
        resolver.registerOutputStreamSupplier(DESTINATION) { throw SecurityException("revoked") }
        val missingDirectory = File(temporaryFolder.root, "missing")
        val gateway = AndroidFileGateway(context, missingDirectory)

        val outcome = gateway.write(LOCATION, BYTES)

        assertThat(outcome).isEqualTo(WriteOutcome.Failed(destinationTouched = false))
        assertThat(deletedUris(resolver)).doesNotContain(DESTINATION)
    }

    @Test
    fun a_security_exception_verifying_the_direct_write_reports_the_destination_touched() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resolver = shadowOf(context.contentResolver)
        resolver.registerOutputStreamSupplier(DESTINATION) { ByteArrayOutputStream() }
        resolver.registerInputStreamSupplier(DESTINATION) { throw SecurityException("revoked") }
        val missingDirectory = File(temporaryFolder.root, "missing")
        val gateway = AndroidFileGateway(context, missingDirectory)

        val outcome = gateway.write(LOCATION, BYTES)

        assertThat(outcome).isEqualTo(WriteOutcome.Failed(destinationTouched = true))
    }

    @Test
    fun a_security_exception_deleting_returns_false() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val authority = "throwing-delete"
        ShadowContentResolver.registerProviderInternal(authority, ThrowingDeleteProvider())
        val gateway = AndroidFileGateway(context, temporaryFolder.root)

        val deleted = gateway.delete(FileLocation("content://$authority/backup.json"))

        assertThat(deleted).isFalse()
    }

    @Test
    fun a_revoked_permission_reading_the_source_maps_to_failed() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resolver = shadowOf(context.contentResolver)
        resolver.registerInputStreamSupplier(DESTINATION) { throw SecurityException("revoked") }
        val gateway = AndroidFileGateway(context, temporaryFolder.root)

        assertThat(gateway.read(LOCATION, READ_LIMIT)).isEqualTo(ReadOutcome.Failed)
    }

    @Test
    fun a_cancellation_reading_the_source_is_rethrown() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resolver = shadowOf(context.contentResolver)
        resolver.registerInputStreamSupplier(DESTINATION) { throw CancellationException("cancelled") }
        val gateway = AndroidFileGateway(context, temporaryFolder.root)

        assertThrows(CancellationException::class.java) { gateway.read(LOCATION, READ_LIMIT) }
    }

    @Test
    fun a_cancellation_writing_the_temporary_file_is_rethrown() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val gateway =
            AndroidFileGateway(context, temporaryFolder.root) { _, _ ->
                throw CancellationException("cancelled")
            }

        assertThrows(CancellationException::class.java) { gateway.write(LOCATION, BYTES) }
    }

    @Test
    fun a_cancellation_opening_the_destination_is_rethrown() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resolver = shadowOf(context.contentResolver)
        resolver.registerOutputStreamSupplier(DESTINATION) { throw CancellationException("cancelled") }
        val missingDirectory = File(temporaryFolder.root, "missing")
        val gateway = AndroidFileGateway(context, missingDirectory)

        assertThrows(CancellationException::class.java) { gateway.write(LOCATION, BYTES) }
    }

    @Test
    fun a_successful_write_copies_the_bytes_and_removes_the_temporary_file() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resolver = shadowOf(context.contentResolver)
        val destination = ByteArrayOutputStream()
        resolver.registerOutputStreamSupplier(DESTINATION) { destination }
        val gateway = AndroidFileGateway(context, temporaryFolder.root)

        val outcome = gateway.write(LOCATION, BYTES)

        assertThat(outcome).isEqualTo(WriteOutcome.Written)
        assertThat(destination.toByteArray()).isEqualTo(BYTES)
        assertThat(temporaryFolder.root.listFiles().orEmpty()).isEmpty()
    }

    private companion object {
        val DESTINATION: Uri = Uri.parse("content://test/backup.json")
        val LOCATION: FileLocation = FileLocation(DESTINATION.toString())
        val BYTES: ByteArray = """{"schemaVersion":1}""".toByteArray(Charsets.UTF_8)
        const val READ_LIMIT: Int = 64
    }
}

private const val GATEWAY_TEST_SDK = 35

@Suppress("DEPRECATION")
private fun deletedUris(resolver: ShadowContentResolver): List<Uri> = resolver.deletedUris

private class FailingOutputStream(
    private val failure: Exception = IOException("disk full"),
) : OutputStream() {
    override fun write(b: Int): Unit = throw failure

    override fun write(
        b: ByteArray,
        off: Int,
        len: Int,
    ): Unit = throw failure
}

private class ThrowingDeleteProvider : ContentProvider() {
    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? = null

    override fun getType(uri: Uri): String? = null

    override fun insert(
        uri: Uri,
        values: ContentValues?,
    ): Uri? = null

    override fun delete(
        uri: Uri,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = throw SecurityException("revoked")

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0
}
