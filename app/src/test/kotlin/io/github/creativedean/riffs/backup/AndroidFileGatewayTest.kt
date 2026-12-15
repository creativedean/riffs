// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.backup

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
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

        val outcome = gateway.write(DESTINATION, BYTES)

        assertThat(outcome).isEqualTo(WriteOutcome.COPY_FAILED)
        assertThat(destinationOpened).isFalse()
        assertThat(deletedUris(resolver)).doesNotContain(DESTINATION)
        assertThat(temporaryFolder.root.listFiles().orEmpty()).isEmpty()
    }

    @Test
    fun a_failed_copy_deletes_the_partial_destination() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resolver = shadowOf(context.contentResolver)
        resolver.registerOutputStreamSupplier(DESTINATION) { FailingOutputStream() }
        val gateway = AndroidFileGateway(context, temporaryFolder.root)

        val outcome = gateway.write(DESTINATION, BYTES)

        assertThat(outcome).isEqualTo(WriteOutcome.COPY_FAILED)
        assertThat(deletedUris(resolver)).contains(DESTINATION)
        assertThat(temporaryFolder.root.listFiles().orEmpty()).isEmpty()
    }

    @Test
    fun a_revoked_permission_opening_the_destination_preserves_the_existing_backup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resolver = shadowOf(context.contentResolver)
        resolver.registerOutputStreamSupplier(DESTINATION) { throw SecurityException("revoked") }
        val gateway = AndroidFileGateway(context, temporaryFolder.root)

        val outcome = gateway.write(DESTINATION, BYTES)

        assertThat(outcome).isEqualTo(WriteOutcome.COPY_FAILED)
        assertThat(deletedUris(resolver)).doesNotContain(DESTINATION)
        assertThat(temporaryFolder.root.listFiles().orEmpty()).isEmpty()
    }

    @Test
    fun a_security_exception_in_the_direct_write_maps_to_a_failed_outcome() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resolver = shadowOf(context.contentResolver)
        resolver.registerOutputStreamSupplier(DESTINATION) { throw SecurityException("revoked") }
        val missingDirectory = File(temporaryFolder.root, "missing")
        val gateway = AndroidFileGateway(context, missingDirectory)

        val outcome = gateway.write(DESTINATION, BYTES)

        assertThat(outcome).isEqualTo(WriteOutcome.DIRECT_WRITE_FAILED)
    }

    @Test
    fun a_revoked_permission_reading_the_source_maps_to_null() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resolver = shadowOf(context.contentResolver)
        resolver.registerInputStreamSupplier(DESTINATION) { throw SecurityException("revoked") }
        val gateway = AndroidFileGateway(context, temporaryFolder.root)

        assertThat(gateway.read(DESTINATION)).isNull()
    }

    @Test
    fun a_successful_write_copies_the_bytes_and_removes_the_temporary_file() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resolver = shadowOf(context.contentResolver)
        val destination = ByteArrayOutputStream()
        resolver.registerOutputStreamSupplier(DESTINATION) { destination }
        val gateway = AndroidFileGateway(context, temporaryFolder.root)

        val outcome = gateway.write(DESTINATION, BYTES)

        assertThat(outcome).isEqualTo(WriteOutcome.WRITTEN)
        assertThat(destination.toByteArray()).isEqualTo(BYTES)
        assertThat(temporaryFolder.root.listFiles().orEmpty()).isEmpty()
    }

    private companion object {
        val DESTINATION: Uri = Uri.parse("content://test/backup.json")
        val BYTES: ByteArray = """{"schemaVersion":1}""".toByteArray(Charsets.UTF_8)
    }
}

private const val GATEWAY_TEST_SDK = 35

@Suppress("DEPRECATION")
private fun deletedUris(resolver: ShadowContentResolver): List<Uri> = resolver.deletedUris

private class FailingOutputStream : OutputStream() {
    override fun write(b: Int): Unit = throw IOException("disk full")

    override fun write(
        b: ByteArray,
        off: Int,
        len: Int,
    ): Unit = throw IOException("disk full")
}
