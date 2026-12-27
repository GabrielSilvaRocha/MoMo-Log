package br.com.mo2log.mobile.cloud

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.util.concurrent.Executor

class Mo2CloudSyncTest {
    private class Drive : Mo2CloudStore {
        var content: String? = null
        var revision = 0
        var error: Exception? = null
        var loseResponse = false
        var duringFind: () -> Unit = {}
        fun put(value: String) {
            content = value
            revision++
        }

        override fun user(token: String) = Mo2CloudUser("Ana Souza", "ana@example.com")
        override fun find(token: String): Mo2RemoteFile? {
            error?.let { throw it }
            duringFind()
            return content?.let { Mo2RemoteFile("id", "r$revision", it) }
        }
        override fun download(token: String, file: Mo2RemoteFile) = content!!
        override fun upload(token: String, current: Mo2RemoteFile?, content: String, fingerprint: String): Mo2RemoteFile {
            put(content)
            if (loseResponse) throw IOException("caiu")
            return find(token)!!
        }
    }

    private class State : Mo2CloudState {
        override var account: String? = null
        override var user: Mo2CloudUser? = null
        override var base: Mo2CloudBase? = null
        override var savedAt = 0L
        override fun clear() {
            account = null
            user = null
            base = null
            savedAt = 0L
        }
    }

    /** O proprio conteudo serve de impressao digital. */
    private class Phone(var data: String) : Mo2CloudHost {
        var training = false
        var rejects = false
        val events = mutableListOf<String>()
        var last: Mo2CloudStatus = Mo2CloudStatus.Idle
        override fun snapshot() = Mo2CloudSnapshot(Mo2CloudLocal(data.isNotEmpty(), data), data)
        override fun canReplaceData() = !training
        override fun replaceData(content: String) {
            if (rejects) throw IllegalArgumentException("versao nova")
            data = content
        }
        override fun onStatus(status: Mo2CloudStatus) { last = status }
        override fun onNewUser() { events += "new" }
        override fun onRestoreAvailable(content: String) { events += "restore:$content" }
        override fun onConflict(content: String) { events += "conflict:$content" }
    }

    private class Tokens(var result: Mo2TokenResult = Mo2TokenResult.Ok("t")) : Mo2TokenSource {
        val discarded = mutableListOf<String>()
        override fun token(account: String, onResult: (Mo2TokenResult) -> Unit) = onResult(result)
        override fun discard(token: String) { discarded += token }
    }

    private class Queue : Executor {
        val tasks = ArrayDeque<Runnable>()
        override fun execute(command: Runnable) { tasks.addLast(command) }
        fun drain() { while (tasks.isNotEmpty()) tasks.removeFirst().run() }
    }

    private val drive = Drive()
    private val state = State()
    private val tokens = Tokens()
    private val queue = Queue()
    private fun sync(phone: Phone) = Mo2CloudSync(state, drive, tokens, phone, queue, queue) { 42L }

    @Test
    fun closedScreenDropsLateAnswersAndTheNextOneSends() {
        val phone = Phone("historico")
        val background = Queue()
        val main = Queue()
        val first = Mo2CloudSync(state, drive, tokens, phone, background, main) { 42L }
        first.signIn("ana")
        background.drain()
        first.close()
        main.drain()
        first.sync()
        assertTrue(background.tasks.isEmpty())
        assertNull(drive.content)
        assertEquals("ana", state.account)

        sync(phone).sync()
        queue.drain()
        assertEquals("historico", drive.content)
    }

    @Test
    fun answerThatArrivesAfterClosingStartsNoNewWork() {
        val background = Queue()
        val main = Queue()
        val sync = Mo2CloudSync(state, drive, tokens, Phone("historico"), background, main) { 42L }
        drive.duringFind = { sync.close() }
        sync.signIn("ana")
        background.drain()
        main.drain()
        assertTrue(background.tasks.isEmpty())
        assertNull(drive.content)
        assertNull(state.base)
    }

    @Test
    fun answerForAnAccountThatLeftDuringTheRequestIsIgnored() {
        val sync = sync(Phone("historico"))
        drive.duringFind = { sync.forget() }
        sync.signIn("ana")
        queue.drain()
        assertNull(drive.content)
        assertNull(state.account)
        assertNull(state.user)
    }

    @Test
    fun existingUserSendsPhoneDataOnFirstLogin() {
        val phone = Phone("historico")
        sync(phone).signIn("ana")
        queue.drain()
        assertEquals("historico", drive.content)
        assertEquals(42L, state.savedAt)
        assertEquals("Ana Souza", state.user?.name)
        assertTrue(phone.events.isEmpty())
    }

    @Test
    fun newUserChoosesAPlanAndNothingIsSentBefore() {
        val phone = Phone("")
        val cloud = sync(phone)
        cloud.signIn("ana")
        queue.drain()
        assertEquals(listOf("new"), phone.events)
        assertNull(drive.content)
        phone.data = "plano"
        cloud.sync()
        queue.drain()
        assertEquals("plano", drive.content)
    }

    @Test
    fun newPhoneRestoresOnlyAfterConfirmation() {
        drive.put("historico")
        val phone = Phone("")
        val cloud = sync(phone)
        cloud.signIn("ana")
        queue.drain()
        assertEquals("", phone.data)
        cloud.restore()
        queue.drain()
        assertEquals("historico", phone.data)
        assertFalse(cloud.hasPendingChanges)
    }

    @Test
    fun conflictNeverPicksASideAlone() {
        drive.put("drive")
        val phone = Phone("celular")
        val cloud = sync(phone)
        cloud.signIn("ana")
        queue.drain()
        assertEquals(listOf("conflict:drive"), phone.events)
        assertEquals("celular", phone.data)
        assertEquals("drive", drive.content)
        cloud.keepPhone()
        queue.drain()
        assertEquals("celular", drive.content)
    }

    @Test
    fun offlineKeepsChangesAndSendsLater() {
        val phone = Phone("a")
        val cloud = sync(phone)
        cloud.signIn("ana")
        queue.drain()
        phone.data = "ab"
        drive.error = IOException("sem rede")
        cloud.sync()
        queue.drain()
        assertEquals(Mo2CloudStatus.Problem(Mo2CloudProblem.Offline), phone.last)
        assertTrue(cloud.hasPendingChanges)
        drive.error = null
        cloud.sync()
        queue.drain()
        assertEquals("ab", drive.content)
        assertFalse(cloud.hasPendingChanges)
    }

    @Test
    fun lostUploadResponseIsNotAConflict() {
        val phone = Phone("a")
        val cloud = sync(phone)
        cloud.signIn("ana")
        queue.drain()
        phone.data = "b"
        drive.loseResponse = true
        cloud.sync()
        queue.drain()
        drive.loseResponse = false
        cloud.sync()
        queue.drain()
        assertTrue(phone.events.isEmpty())
        assertFalse(cloud.hasPendingChanges)
    }

    @Test
    fun changesFromAnotherPhoneWaitForTheWorkoutToEnd() {
        val phone = Phone("a")
        val cloud = sync(phone)
        cloud.signIn("ana")
        queue.drain()
        drive.put("outro celular")
        phone.training = true
        cloud.sync()
        queue.drain()
        assertEquals("a", phone.data)
        phone.training = false
        cloud.sync()
        queue.drain()
        assertEquals("outro celular", phone.data)
    }

    @Test
    fun changeMadeDuringUploadIsSentNext() {
        val phone = Phone("a")
        val cloud = sync(phone)
        cloud.signIn("ana")
        phone.data = "ab"
        cloud.sync()
        queue.drain()
        assertEquals("ab", drive.content)
        assertFalse(cloud.hasPendingChanges)
    }

    @Test
    fun unreadableDriveDataLeavesBothSidesUntouched() {
        val phone = Phone("a")
        val cloud = sync(phone)
        cloud.signIn("ana")
        queue.drain()
        drive.put("formato novo")
        phone.rejects = true
        cloud.sync()
        queue.drain()
        assertEquals(Mo2CloudStatus.Problem(Mo2CloudProblem.UnreadableData), phone.last)
        assertEquals("a", phone.data)
        assertEquals("formato novo", drive.content)
    }

    @Test
    fun resultsOfALeftAccountAreIgnored() {
        val phone = Phone("ana")
        val cloud = sync(phone)
        cloud.signIn("ana")
        cloud.forget()
        queue.drain()
        assertNull(state.base)
        assertNull(state.account)
        assertNull(drive.content)
    }

    @Test
    fun expiredTokenIsDiscardedAndConsentIsReported() {
        val phone = Phone("a")
        val cloud = sync(phone)
        drive.error = Mo2DriveException(401, "authError")
        cloud.signIn("ana")
        queue.drain()
        assertEquals(listOf("t"), tokens.discarded)
        tokens.result = Mo2TokenResult.NeedsConsent
        cloud.sync()
        queue.drain()
        assertEquals(Mo2CloudStatus.Problem(Mo2CloudProblem.NeedsConsent), phone.last)
    }
}
