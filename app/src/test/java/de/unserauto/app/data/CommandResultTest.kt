package de.unserauto.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class CommandResultTest {
    private fun failure(reason: CommandFailure) = CommandResult.Failure(reason)

    @Test
    fun `explicit confirmation is success`() {
        assertEquals(CommandResult.Success, CommandResult.parse("Standlicht: Abgeschlossen"))
        assertEquals(CommandResult.Success, CommandResult.parse("Türen verriegeln: Alle Türen verriegelt", wantLocked = true))
        assertEquals(CommandResult.Success, CommandResult.parse("Türen entriegeln: Alle Türen entriegelt", wantLocked = false))
    }

    @Test
    fun `refusals are never success`() {
        assertEquals(failure(CommandFailure.DOOR_OPEN), CommandResult.parse("Türen verriegeln: Verworfen - Tür offen", true))
        assertEquals(failure(CommandFailure.KEY_INSIDE), CommandResult.parse("Türen verriegeln: Abgelehnt - Schlüssel im Fahrzeug", true))
        assertEquals(failure(CommandFailure.TIMEOUT), CommandResult.parse("Türen entriegeln: Zeitüberschreitung", false))
        assertEquals(failure(CommandFailure.RATE_LIMIT), CommandResult.parse("Aufwecken: Ratenlimit überschritten (6 pro 20 Minuten)"))
        assertEquals(failure(CommandFailure.REFUSED), CommandResult.parse("Türen entriegeln: Fehlgeschlagen", false))
    }

    @Test
    fun `opposite door state is not success`() {
        assertEquals(failure(CommandFailure.UNCLEAR), CommandResult.parse("Türen verriegeln: Alle Türen entriegelt", wantLocked = true))
    }

    @Test
    fun `intermediate steps keep waiting`() {
        for (s in listOf("Akzeptiert", "Fahrzeug aufwecken", "Status wird geprüft", "Weitergeleitet")) {
            assertEquals(CommandResult.InProgress, CommandResult.parse("Türen verriegeln: $s", true))
        }
    }

    @Test
    fun `unknown or missing text is unclear`() {
        assertEquals(failure(CommandFailure.UNCLEAR), CommandResult.parse("Türen verriegeln: Etwas Neues", true))
        assertEquals(failure(CommandFailure.UNCLEAR), CommandResult.parse(null))
    }
}
