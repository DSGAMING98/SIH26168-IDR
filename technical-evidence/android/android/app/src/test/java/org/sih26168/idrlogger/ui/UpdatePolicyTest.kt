package org.sih26168.idrlogger.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatePolicyTest {
    private val path = "downloads/NavGhost-Android-v2.4.5.apk"
    private val hash = "a".repeat(64)

    @Test fun newerPublishedReleaseRequiresUpdate() {
        assertTrue(UpdatePolicy.requiresUpdate(44, 46, true, path, hash))
        assertFalse(UpdatePolicy.requiresUpdate(46, 46, true, path, hash))
        assertFalse(UpdatePolicy.requiresUpdate(44, 46, false, path, hash))
    }

    @Test fun invalidManifestCannotLockTheApp() {
        assertFalse(UpdatePolicy.requiresUpdate(44, 46, true, "https://other.example/app.apk", hash))
        assertFalse(UpdatePolicy.requiresUpdate(44, 46, true, "downloads/../other.apk", hash))
        assertFalse(UpdatePolicy.requiresUpdate(44, 46, true, path, "missing"))
    }
}
