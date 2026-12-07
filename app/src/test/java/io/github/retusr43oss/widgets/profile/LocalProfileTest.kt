package io.github.retusr43oss.widgets.profile

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalProfileTest {
    @Test fun schoolProfileRequiresNameClassAndSection() {
        assertTrue(LocalProfile(UserRole.SCHOOL, "Alex", "7", "A").isComplete)
        assertFalse(LocalProfile(UserRole.SCHOOL, "Alex", "7", "").isComplete)
        assertFalse(LocalProfile(UserRole.SCHOOL, "", "7", "A").isComplete)
    }

    @Test fun studentProfileRequiresNameCourseAndGroup() {
        assertTrue(LocalProfile(UserRole.STUDENT, "Alex", course = "1", group = "CS-1").isComplete)
        assertFalse(LocalProfile(UserRole.STUDENT, "Alex", course = "1", group = "").isComplete)
    }
}
