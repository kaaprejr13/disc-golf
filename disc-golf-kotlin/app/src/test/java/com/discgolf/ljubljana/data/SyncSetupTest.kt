package com.discgolf.ljubljana.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncSetupTest {
    @Test fun httpsIsAlwaysAllowed() {
        assertTrue(SyncUrls.isAllowed("https://sync.example.com"))
        assertTrue(SyncUrls.isAllowed("https://192.168.1.10:8443"))
    }

    @Test fun plainHttpOnlyInsideTheTailnet() {
        assertTrue(SyncUrls.isAllowed("http://truenas.tail1234.ts.net:30090"))
        assertTrue(SyncUrls.isAllowed("http://100.101.102.103:30090"))
        assertTrue(SyncUrls.isAllowed("http://100.64.0.1"))
        assertTrue(SyncUrls.isAllowed("http://[fd7a:115c:a1e0::1]:30090"))
        assertTrue(SyncUrls.isAllowed("http://localhost:8090"))
        assertFalse(SyncUrls.isAllowed("http://192.168.1.10:30090"))   // LAN: token in the clear
        assertFalse(SyncUrls.isAllowed("http://100.128.0.1"))          // outside 100.64.0.0/10
        assertFalse(SyncUrls.isAllowed("http://myhome.duckdns.org"))
        assertFalse(SyncUrls.isAllowed("ftp://100.64.0.1"))
        assertFalse(SyncUrls.isAllowed("not a url"))
    }

    @Test fun groupCodeRoundTripsAndToleratesLineBreaks() {
        val code = SyncCode.encode("http://truenas.tail1234.ts.net:30090", "ljubljana", "t0k3n")
        assertEquals(Triple("http://truenas.tail1234.ts.net:30090", "ljubljana", "t0k3n"), SyncCode.decode(code))
        val wrapped = code.chunked(20).joinToString("\n")                    // pasted from a chat app
        assertEquals("ljubljana", SyncCode.decode(wrapped)!!.second)
        assertNull(SyncCode.decode("not base64 !!"))
        assertNull(SyncCode.decode(SyncCode.encode("http://x", "", "t")))       // blank part
    }
}
