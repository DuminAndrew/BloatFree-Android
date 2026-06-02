package app.bloatfree.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for [CommandResult.isSuccess] — the contract the ViewModel relies
 * on to count successes/failures after a batch of `pm` commands.
 */
class CommandResultTest {

    private fun result(exit: Int) = CommandResult(
        command = "pm disable-user --user 0 com.example",
        exitCode = exit,
        stdout = "",
        stderr = "",
    )

    @Test
    fun `exit code zero is success`() {
        assertTrue(result(0).isSuccess)
    }

    @Test
    fun `non-zero exit codes are failures`() {
        assertFalse(result(1).isSuccess)
        assertFalse(result(255).isSuccess)
        assertFalse(result(-1).isSuccess)
    }
}
