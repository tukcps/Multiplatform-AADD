import io.github.tukcps.aadd.dd.AADD
import io.github.tukcps.aadd.dd.minus
import io.github.tukcps.aadd.values.AffineForm.Companion.math
import io.github.tukcps.aadd.values.bounds.DoubleBoundMath
import io.github.tukcps.aadd.values.bounds.DoubleBoundMath.toDouble
import io.github.tukcps.aadd.values.bounds.toDoubleBound
import io.github.tukcps.aadd.values.real.ia.RealRange
import io.github.tukcps.aadd.values.real.rounding.Rounding
import kotlin.math.nextDown
import kotlin.math.nextUp
import kotlin.test.*

class IssuesTests {

    @Test
    fun issueZeroRoundedWrong() {
        val nr = math.add(0.0, 0.0, Rounding.UP)
        assertEquals(0.0, nr)
    }

    @Test
    fun mwe() : Unit = io.github.tukcps.aadd.DDBuilder().run {
        val a = 2.1
        val b = 0.8

        fun case(a : AADD.Leaf, b : AADD.Leaf) {
            val r = a - b
            r as AADD.Leaf
            val rr = RealRange(
                min = DoubleBoundMath.subtract(a.min, b.max, Rounding.DOWN)!!,
                max = DoubleBoundMath.subtract(a.max, b.min, Rounding.UP)!!
            )
            val rrd = RealRange(
                min = rr.min.toDouble().nextUp().toDoubleBound()!!,
                max = rr.max.toDouble().nextDown().toDoubleBound()!!
            )
            assertTrue(r.min <= rr.min, "r.min (${r.min}) must be <= rr.min (${rr.min})")
            assertTrue(r.max >= rr.max, "r.max (${r.max}) must be >= rr.max (${rr.max})")
        }

        case(real(a.nextDown() .. a), leaf(b))
        case(real(a .. a.nextUp()), leaf(b))
    }
}