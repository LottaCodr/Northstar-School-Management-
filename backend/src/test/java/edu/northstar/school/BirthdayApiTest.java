package edu.northstar.school;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.northstar.school.celebrations.Birthdays;
import edu.northstar.school.staff.StaffMember;
import edu.northstar.school.staff.StaffRepository;
import edu.northstar.school.student.Student;
import edu.northstar.school.student.StudentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Birthday automation: daily run, idempotency, upcoming list, RBAC, leap-day rules. */
@SpringBootTest
@AutoConfigureMockMvc
class BirthdayApiTest {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    @Autowired MockMvc mvc;
    @Autowired StudentRepository students;
    @Autowired StaffRepository staff;

    @Test
    void leapDayBirthdaysAreObservedOnFeb28InNonLeapYears() {
        LocalDate leapDob = LocalDate.of(2016, 2, 29);
        assertTrue(Birthdays.matchesOn(leapDob, LocalDate.of(2024, 2, 29)));   // leap year: exact day
        assertTrue(Birthdays.matchesOn(leapDob, LocalDate.of(2025, 2, 28)));   // non-leap: observed Feb 28
        assertFalse(Birthdays.matchesOn(leapDob, LocalDate.of(2025, 3, 1)));
        assertEquals(LocalDate.of(2025, 2, 28), Birthdays.nextBirthday(leapDob, LocalDate.of(2025, 1, 1)));
        assertEquals(LocalDate.of(2024, 2, 29), Birthdays.nextBirthday(leapDob, LocalDate.of(2023, 12, 31)));
        assertEquals(9, Birthdays.turningAge(leapDob, 2025));

        LocalDate regular = LocalDate.of(2010, 7, 4);
        assertTrue(Birthdays.matchesOn(regular, LocalDate.of(2026, 7, 4)));
        assertFalse(Birthdays.matchesOn(regular, LocalDate.of(2026, 7, 3)));
    }

    @Test
    void dailyRunPublishesAnnouncementsOnce() throws Exception {
        String admin = TestSupport.login(mvc, "admin", "admin123");
        String teacher = TestSupport.login(mvc, "teacher", "teacher123");
        String parent = TestSupport.login(mvc, "parent", "parent123");

        // Seed a student and a staff member whose birthday is today (idempotent across shared contexts).
        if (!students.existsByStudentNumber("NS-BDAY-1")) {
            Student s = new Student("NS-BDAY-1", "Birthday", "Kid", "birthday.kid@northstar.edu", "Grade 7", "7C · Blue");
            s.setDateOfBirth(LocalDate.now().minusYears(12));
            students.save(s);
        }
        if (!staff.existsByStaffNumber("ST-BDAY")) {
            StaffMember m = new StaffMember("ST-BDAY", "Birthday", "Teacher", "birthday.teacher@northstar.edu",
                    "Music Teacher", "Arts", LocalDate.now().minusYears(6));
            m.setDateOfBirth(LocalDate.now().minusYears(30));
            staff.save(m);
        }

        // First run of the day posts one announcement per audience.
        MvcResult run = mvc.perform(post("/api/v1/birthdays/run").header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk()).andReturn();
        JsonNode result = MAPPER.readTree(run.getResponse().getContentAsString());
        assertTrue(result.path("studentsCelebrated").asInt() >= 1);
        assertTrue(result.path("staffCelebrated").asInt() >= 1);
        assertEquals(2, result.path("announcementsCreated").asInt());
        assertFalse(result.path("alreadyRan").asBoolean());

        // The announcements are published and visible in the shared feed.
        MvcResult feed = mvc.perform(get("/api/v1/announcements").header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk()).andReturn();
        String feedBody = feed.getResponse().getContentAsString();
        assertTrue(feedBody.contains("Happy birthday to our students"));
        assertTrue(feedBody.contains("Happy birthday to our staff"));
        assertTrue(feedBody.contains("Birthday Kid"));
        assertTrue(feedBody.contains("Birthday Teacher"));

        // Second run on the same day is a no-op (idempotent).
        MvcResult rerun = mvc.perform(post("/api/v1/birthdays/run").header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk()).andReturn();
        JsonNode rerunResult = MAPPER.readTree(rerun.getResponse().getContentAsString());
        assertEquals(0, rerunResult.path("announcementsCreated").asInt());
        assertTrue(rerunResult.path("alreadyRan").asBoolean());

        // Upcoming list surfaces today's celebrants for staff-side roles.
        MvcResult upcoming = mvc.perform(get("/api/v1/birthdays/upcoming?days=3").header("Authorization", "Bearer " + teacher))
                .andExpect(status().isOk()).andReturn();
        String upcomingBody = upcoming.getResponse().getContentAsString();
        assertTrue(upcomingBody.contains("Birthday Kid"));
        assertTrue(upcomingBody.contains("Birthday Teacher"));

        // RBAC: parent/student roles may not read other people's DOBs; non-admin may not trigger runs.
        mvc.perform(get("/api/v1/birthdays/upcoming").header("Authorization", "Bearer " + parent))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/birthdays/run").header("Authorization", "Bearer " + teacher))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/birthdays/upcoming"))
                .andExpect(status().isUnauthorized());
    }
}
