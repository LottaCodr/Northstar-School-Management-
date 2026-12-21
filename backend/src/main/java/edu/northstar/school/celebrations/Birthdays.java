package edu.northstar.school.celebrations;

import java.time.LocalDate;
import java.time.Year;

/**
 * Birthday date rules. Leap-day (Feb 29) birthdays are celebrated on Feb 28
 * in non-leap years — the common school convention.
 */
public final class Birthdays {
    private Birthdays() { }

    /** Does this date of birth celebrate on the given day? */
    public static boolean matchesOn(LocalDate dateOfBirth, LocalDate day) {
        if (dateOfBirth == null || day == null) return false;
        return birthdayInYear(dateOfBirth, day.getYear()).equals(day);
    }

    /** The calendar day this birthday is observed in a given year. */
    public static LocalDate birthdayInYear(LocalDate dateOfBirth, int year) {
        if (dateOfBirth.getMonthValue() == 2 && dateOfBirth.getDayOfMonth() == 29 && !Year.isLeap(year)) {
            return LocalDate.of(year, 2, 28);
        }
        return dateOfBirth.withYear(year);
    }

    /** The next observed birthday strictly on or after {@code from}. */
    public static LocalDate nextBirthday(LocalDate dateOfBirth, LocalDate from) {
        LocalDate candidate = birthdayInYear(dateOfBirth, from.getYear());
        return candidate.isBefore(from) ? birthdayInYear(dateOfBirth, from.getYear() + 1) : candidate;
    }

    /** Age the person turns on their birthday in {@code year}. */
    public static int turningAge(LocalDate dateOfBirth, int year) {
        return year - dateOfBirth.getYear();
    }
}
