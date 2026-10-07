package values.real.aa

import io.github.tukcps.aadd.values.real.ia.RealRange
import io.github.tukcps.aadd.values.AffineForm
import io.github.tukcps.aadd.DDBuilder
import io.github.tukcps.aadd.values.real.aa.*
import kotlin.test.*

class MinimaxApproximationTests {

    private val bugBuilder = DDBuilder()
    private fun afRange(lo: Double, hi: Double) = AffineForm.range(bugBuilder, lo..hi)

    @Test fun minimaxRejectsNonFiniteApproximation() {
        val x = afRange(1.0, 2.0)
        val l = MinimaxApproximation.linearize(SqrtFunction, x)
        assertNotNull(l)
        assertTrue(l.alpha.isFinite() && l.delta.isFinite() && l.noise.isFinite())
        // exp has no inverse derivative -> no minimax approximation (falls back to Taylor/IA)
        assertNull(MinimaxApproximation.linearize(ExpFunction, x))
    }
}
