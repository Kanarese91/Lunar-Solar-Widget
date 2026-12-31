package com.lunarsolar.widget;

import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Pure-Java astronomical ephemeris engine (Meeus Ch. 25 & 47) with zero
 * Android or network dependencies. Defaults to Bengaluru, India (IST) and
 * Nirayana / Sidereal Panchanga Ayana (Lahiri ayanamsa).
 */
public final class AstronomyEngine {

    public static final double SYNODIC_MONTH = 29.530588861;
    public static final double DEFAULT_LAT = 12.9716;
    public static final double DEFAULT_LON = 77.5946;
    public static final String DEFAULT_CITY = "Bengaluru, India";
    public static final String DEFAULT_TZ = "Asia/Kolkata";

    private static final double DEG2RAD = Math.PI / 180.0;
    private static final double RAD2DEG = 180.0 / Math.PI;

    public static final class City {
        public final String name;
        public final double lat;
        public final double lon;
        public final String tzId;

        public City(String name, double lat, double lon, String tzId) {
            this.name = name;
            this.lat = lat;
            this.lon = lon;
            this.tzId = tzId;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    public static final City[] PRESET_CITIES = new City[]{
        new City("Bengaluru, India", 12.9716, 77.5946, "Asia/Kolkata"),
        new City("Mysuru, India", 12.2958, 76.6394, "Asia/Kolkata"),
        new City("Chennai, India", 13.0827, 80.2707, "Asia/Kolkata"),
        new City("Hyderabad, India", 17.3850, 78.4867, "Asia/Kolkata"),
        new City("Mumbai, India", 19.0760, 72.8777, "Asia/Kolkata"),
        new City("New Delhi, India", 28.6139, 77.2090, "Asia/Kolkata"),
        new City("Kolkata, India", 22.5726, 88.3639, "Asia/Kolkata"),
        new City("Dubai, UAE", 25.2048, 55.2708, "Asia/Dubai"),
        new City("London, UK", 51.5074, -0.1278, "Europe/London"),
        new City("New York, USA", 40.7128, -74.0060, "America/New_York"),
        new City("San Francisco, USA", 37.7749, -122.4194, "America/Los_Angeles"),
        new City("Tokyo, Japan", 35.6762, 139.6503, "Asia/Tokyo"),
        new City("Sydney, Australia", -33.8688, 151.2093, "Australia/Sydney")
    };

    public static final class CelestialSnapshot {
        public final long epochMillis;
        public final double lat;
        public final double lon;
        public final TimeZone timeZone;
        public final String locationLabel;
        public final String tzShortLabel;

        // Lunar
        public final double moonIlluminationPct; // 0..100
        public final double moonAgeDays;         // 0..29.53
        public final double moonPhaseFraction;   // 0=New, 0.25=FirstQ, 0.5=Full, 0.75=LastQ
        public final double moonElongationDeg;   // 0..360
        public final boolean isWaxing;
        public final String moonPhaseName;
        public final double daysToNextFullMoon;
        public final double daysToNextNewMoon;
        public final String nextMajorPhaseLabel; // "NEXT FULL" or "NEXT NEW"
        public final String nextMajorPhaseText;  // e.g. "4d 12h" or "12d"
        public final String moonriseText;
        public final String moonsetText;

        // Solar & Earth
        public final double sunEclipticLonDeg;   // 0..360 tropical
        public final double sunSiderealLonDeg;   // 0..360 sidereal (Lahiri)
        public final double sunDeclinationDeg;   // -23.44..+23.44
        public final double subsolarLatDeg;
        public final double subsolarLonDeg;
        public final boolean isUttarayana;
        public final boolean usedSiderealMode;
        public final double ayanaProgress;       // 0..1 within active Ayana
        public final double sunlightCoveragePct; // Earth illuminated fraction ~50.1%
        public final double daylightHours;
        public final String daylightText;
        public final String sunriseText;
        public final String sunsetText;
        public final String dateLabel;
        public final String updatedTimeText;

        CelestialSnapshot(
                long epochMillis, double lat, double lon, TimeZone timeZone,
                String locationLabel, String tzShortLabel,
                double moonIlluminationPct, double moonAgeDays, double moonPhaseFraction,
                double moonElongationDeg, boolean isWaxing, String moonPhaseName,
                double daysToNextFullMoon, double daysToNextNewMoon,
                String nextMajorPhaseLabel, String nextMajorPhaseText,
                String moonriseText, String moonsetText,
                double sunEclipticLonDeg, double sunSiderealLonDeg, double sunDeclinationDeg,
                double subsolarLatDeg, double subsolarLonDeg,
                boolean isUttarayana, boolean usedSiderealMode, double ayanaProgress,
                double sunlightCoveragePct, double daylightHours, String daylightText,
                String sunriseText, String sunsetText,
                String dateLabel, String updatedTimeText) {
            this.epochMillis = epochMillis;
            this.lat = lat;
            this.lon = lon;
            this.timeZone = timeZone;
            this.locationLabel = locationLabel;
            this.tzShortLabel = tzShortLabel;
            this.moonIlluminationPct = moonIlluminationPct;
            this.moonAgeDays = moonAgeDays;
            this.moonPhaseFraction = moonPhaseFraction;
            this.moonElongationDeg = moonElongationDeg;
            this.isWaxing = isWaxing;
            this.moonPhaseName = moonPhaseName;
            this.daysToNextFullMoon = daysToNextFullMoon;
            this.daysToNextNewMoon = daysToNextNewMoon;
            this.nextMajorPhaseLabel = nextMajorPhaseLabel;
            this.nextMajorPhaseText = nextMajorPhaseText;
            this.moonriseText = moonriseText;
            this.moonsetText = moonsetText;
            this.sunEclipticLonDeg = sunEclipticLonDeg;
            this.sunSiderealLonDeg = sunSiderealLonDeg;
            this.sunDeclinationDeg = sunDeclinationDeg;
            this.subsolarLatDeg = subsolarLatDeg;
            this.subsolarLonDeg = subsolarLonDeg;
            this.isUttarayana = isUttarayana;
            this.usedSiderealMode = usedSiderealMode;
            this.ayanaProgress = ayanaProgress;
            this.sunlightCoveragePct = sunlightCoveragePct;
            this.daylightHours = daylightHours;
            this.daylightText = daylightText;
            this.sunriseText = sunriseText;
            this.sunsetText = sunsetText;
            this.dateLabel = dateLabel;
            this.updatedTimeText = updatedTimeText;
        }
    }

    private AstronomyEngine() {}

    public static double toJulianDate(long epochMillis) {
        return epochMillis / 86400000.0 + 2440587.5;
    }

    private static double norm360(double deg) {
        double r = deg % 360.0;
        return r < 0 ? r + 360.0 : r;
    }

    private static double norm180(double deg) {
        double r = (deg + 180.0) % 360.0;
        if (r < 0) r += 360.0;
        return r - 180.0;
    }

    /** Returns [raRad, decRad, eclipticLonDeg, eqTimeMinutes, distAU]. */
    public static double[] sunEquatorial(double jd) {
        double d = jd - 2451545.0;
        double T = d / 36525.0;

        double L0 = norm360(280.46646 + 36000.76983 * T + 0.0003032 * T * T);
        double M = norm360(357.52911 + 35999.05029 * T - 0.0001537 * T * T);
        double Mr = M * DEG2RAD;

        double C = (1.914602 - 0.004817 * T - 0.000014 * T * T) * Math.sin(Mr)
                 + (0.019993 - 0.000101 * T) * Math.sin(2 * Mr)
                 + 0.000289 * Math.sin(3 * Mr);
        double trueLon = norm360(L0 + C);

        double omega = (125.04 - 1934.136 * T) * DEG2RAD;
        double appLon = norm360(trueLon - 0.00569 - 0.00478 * Math.sin(omega));

        double e = 0.016708634 - 0.000042037 * T - 0.0000001267 * T * T;
        double trueAnom = (M + C) * DEG2RAD;
        double distAU = (1.000001018 * (1 - e * e)) / (1 + e * Math.cos(trueAnom));

        double eps0 = 23.439291 - 0.0130042 * T;
        double eps = (eps0 + 0.00256 * Math.cos(omega)) * DEG2RAD;
        double lam = appLon * DEG2RAD;

        double ra = Math.atan2(Math.cos(eps) * Math.sin(lam), Math.cos(lam));
        if (ra < 0) ra += 2 * Math.PI;
        double dec = Math.asin(Math.sin(eps) * Math.sin(lam));

        double y = Math.tan(eps / 2.0);
        y *= y;
        double L0r = L0 * DEG2RAD;
        double eqTime = 4.0 * RAD2DEG * (
                y * Math.sin(2 * L0r)
                - 2 * e * Math.sin(Mr)
                + 4 * e * y * Math.sin(Mr) * Math.cos(2 * L0r)
                - 0.5 * y * y * Math.sin(4 * L0r)
                - 1.25 * e * e * Math.sin(2 * Mr)
        );
        return new double[]{ra, dec, appLon, eqTime, distAU};
    }

    /** Returns [raRad, decRad, eclipticLonDeg, distKm]. */
    public static double[] moonEquatorial(double jd) {
        double d = jd - 2451545.0;
        double T = d / 36525.0;

        double Lp = norm360(218.3164477 + 481267.88123421 * T - 0.0015786 * T * T);
        double D  = norm360(297.8501921 + 445267.1114034 * T - 0.0018819 * T * T);
        double M  = norm360(357.5291092 + 35999.0502909 * T - 0.0001536 * T * T);
        double Mp = norm360(134.9633964 + 477198.8675055 * T + 0.0087414 * T * T);
        double F  = norm360(93.2720950  + 483202.0175233 * T - 0.0036539 * T * T);

        double Dr = D * DEG2RAD;
        double Mr = M * DEG2RAD;
        double Mpr = Mp * DEG2RAD;
        double Fr = F * DEG2RAD;

        double lon = Lp
                + 6.288774 * Math.sin(Mpr)
                + 1.274027 * Math.sin(2 * Dr - Mpr)
                + 0.658314 * Math.sin(2 * Dr)
                + 0.213618 * Math.sin(2 * Mpr)
                - 0.185116 * Math.sin(Mr)
                - 0.114332 * Math.sin(2 * Fr)
                + 0.058793 * Math.sin(2 * Dr - 2 * Mpr)
                + 0.057066 * Math.sin(2 * Dr - Mr - Mpr)
                + 0.053322 * Math.sin(2 * Dr + Mpr)
                + 0.045758 * Math.sin(2 * Dr - Mr)
                - 0.040923 * Math.sin(Mr - Mpr)
                - 0.034720 * Math.sin(Dr)
                - 0.030383 * Math.sin(Mr + Mpr)
                + 0.015327 * Math.sin(2 * Dr - 2 * Fr)
                - 0.012528 * Math.sin(Mpr + 2 * Fr)
                + 0.010980 * Math.sin(Mpr - 2 * Fr);
        lon = norm360(lon);

        double lat = 5.128122 * Math.sin(Fr)
                + 0.280602 * Math.sin(Mpr + Fr)
                + 0.277693 * Math.sin(Mpr - Fr)
                + 0.173237 * Math.sin(2 * Dr - Fr)
                + 0.055413 * Math.sin(2 * Dr - Mpr + Fr)
                + 0.046271 * Math.sin(2 * Dr - Mpr - Fr)
                + 0.032573 * Math.sin(2 * Dr + Fr)
                + 0.017198 * Math.sin(2 * Mpr + Fr);

        double distKm = 385000.56
                - 20905.355 * Math.cos(Mpr)
                - 3699.111 * Math.cos(2 * Dr - Mpr)
                - 2955.968 * Math.cos(2 * Dr)
                - 569.925 * Math.cos(2 * Mpr);

        double eps = (23.439291 - 0.0130042 * T) * DEG2RAD;
        double lr = lon * DEG2RAD;
        double br = lat * DEG2RAD;

        double ra = Math.atan2(
                Math.sin(lr) * Math.cos(eps) - Math.tan(br) * Math.sin(eps),
                Math.cos(lr)
        );
        if (ra < 0) ra += 2 * Math.PI;
        double dec = Math.asin(
                Math.sin(br) * Math.cos(eps) + Math.cos(br) * Math.sin(eps) * Math.sin(lr)
        );

        return new double[]{ra, dec, lon, distKm};
    }

    private static double gmstDeg(double jd) {
        double d = jd - 2451545.0;
        double T = d / 36525.0;
        return norm360(280.46061837 + 360.98564736629 * d + 0.000387933 * T * T - T * T * T / 38710000.0);
    }

    private static double bodyAltitudeDeg(double jd, double latDeg, double lonDeg, boolean isMoon) {
        double[] eq = isMoon ? moonEquatorial(jd) : sunEquatorial(jd);
        double raDeg = eq[0] * RAD2DEG;
        double dec = eq[1];
        double lstDeg = norm360(gmstDeg(jd) + lonDeg);
        double ha = norm180(lstDeg - raDeg) * DEG2RAD;
        double lat = latDeg * DEG2RAD;
        double sinAlt = Math.sin(lat) * Math.sin(dec) + Math.cos(lat) * Math.cos(dec) * Math.cos(ha);
        sinAlt = Math.max(-1.0, Math.min(1.0, sinAlt));
        double alt = Math.asin(sinAlt) * RAD2DEG;
        if (isMoon) {
            double distKm = eq[3];
            double hp = Math.asin(6378.14 / distKm) * RAD2DEG;
            alt -= hp * Math.cos(alt * DEG2RAD);
        }
        return alt;
    }

    private static long refineCrossing(long t0, long t1, double lat, double lon, boolean isMoon, double targetAlt) {
        long lo = t0, hi = t1;
        double fLo = bodyAltitudeDeg(toJulianDate(lo), lat, lon, isMoon) - targetAlt;
        for (int i = 0; i < 16; i++) {
            long mid = (lo + hi) >>> 1;
            double fMid = bodyAltitudeDeg(toJulianDate(mid), lat, lon, isMoon) - targetAlt;
            if ((fLo <= 0 && fMid <= 0) || (fLo > 0 && fMid > 0)) {
                lo = mid;
                fLo = fMid;
            } else {
                hi = mid;
            }
        }
        return (lo + hi) >>> 1;
    }

    private static long[] findRiseSetForDay(long dayStartMillis, double lat, double lon, boolean isMoon) {
        double target = isMoon ? -0.35 : -0.833;
        long rise = -1, set = -1;
        long step = 10 * 60 * 1000L;
        double prev = bodyAltitudeDeg(toJulianDate(dayStartMillis), lat, lon, isMoon) - target;
        for (long t = dayStartMillis + step; t <= dayStartMillis + 86400000L; t += step) {
            double cur = bodyAltitudeDeg(toJulianDate(t), lat, lon, isMoon) - target;
            if (rise < 0 && prev < 0 && cur >= 0) {
                rise = refineCrossing(t - step, t, lat, lon, isMoon, target);
            } else if (set < 0 && prev >= 0 && cur < 0) {
                set = refineCrossing(t - step, t, lat, lon, isMoon, target);
            }
            prev = cur;
        }
        return new long[]{rise, set};
    }

    public static String formatTime(long epochMillis, TimeZone tz, boolean use24h) {
        if (epochMillis < 0) return "--:--";
        Calendar c = Calendar.getInstance(tz);
        c.setTimeInMillis(epochMillis);
        int h = c.get(Calendar.HOUR_OF_DAY);
        int m = c.get(Calendar.MINUTE);
        if (use24h) {
            return String.format(Locale.US, "%02d:%02d", h, m);
        }
        String ampm = h >= 12 ? "PM" : "AM";
        int h12 = h % 12;
        if (h12 == 0) h12 = 12;
        return String.format(Locale.US, "%d:%02d %s", h12, m, ampm);
    }

    private static String phaseNameFromFraction(double f) {
        if (f < 0.03 || f > 0.97) return "New Moon";
        if (f < 0.22) return "Waxing Crescent";
        if (f < 0.28) return "First Quarter";
        if (f < 0.47) return "Waxing Gibbous";
        if (f < 0.53) return "Full Moon";
        if (f < 0.72) return "Waning Gibbous";
        if (f < 0.78) return "Last Quarter";
        return "Waning Crescent";
    }

    private static String formatCountdown(double days) {
        if (days < 0.04) return "TODAY";
        int d = (int) Math.floor(days);
        int h = (int) Math.round((days - d) * 24.0);
        if (h == 24) { d++; h = 0; }
        if (d == 0) return h + "h";
        return d + "d " + String.format(Locale.US, "%02dh", h);
    }

    public static String tzAbbrev(TimeZone tz, long epochMillis) {
        String id = tz.getID();
        if ("Asia/Kolkata".equals(id) || "Asia/Calcutta".equals(id)) return "IST";
        if ("UTC".equals(id)) return "UTC";
        return tz.getDisplayName(tz.inDaylightTime(new java.util.Date(epochMillis)), TimeZone.SHORT, Locale.US);
    }

    public static CelestialSnapshot compute(long epochMillis, double lat, double lon,
                                            TimeZone tz, String locationLabel,
                                            boolean use24h, boolean siderealMode) {
        double jd = toJulianDate(epochMillis);
        double[] sun = sunEquatorial(jd);
        double[] moon = moonEquatorial(jd);

        double sunLon = sun[2];
        double sunDecDeg = sun[1] * RAD2DEG;
        double sunRaDeg = sun[0] * RAD2DEG;
        double moonLon = moon[2];

        double subsolarLat = sunDecDeg;
        double subsolarLon = norm180(sunRaDeg - gmstDeg(jd));

        // Lahiri Nirayana ayanamsa (~24.22° in 2026)
        double yearsSince2000 = (jd - 2451545.0) / 365.25;
        double lahiri = 23.857 + 0.013969 * yearsSince2000;
        double sunSidereal = norm360(sunLon - lahiri);

        // Panchanga Ayana Rule:
        // Sidereal/Nirayana (default): Makara Sankranti (270°) -> Karkataka Sankranti (90°) = UTTARAYANA
        //                              Karkataka Sankranti (90°) -> Makara Sankranti (270°) = DAKSHINAYANA
        boolean isUttarayana;
        double ayanaProgress;
        double refLon = siderealMode ? sunSidereal : sunLon;
        if (refLon >= 270.0 || refLon < 90.0) {
            isUttarayana = true;
            double delta = (refLon >= 270.0) ? (refLon - 270.0) : (refLon + 90.0);
            ayanaProgress = delta / 180.0;
        } else {
            isUttarayana = false;
            ayanaProgress = (refLon - 90.0) / 180.0;
        }
        ayanaProgress = Math.max(0.0, Math.min(1.0, ayanaProgress));

        // Moon phase from elongation
        double elongation = norm360(moonLon - sunLon);
        double phaseFraction = elongation / 360.0;
        double illumPct = 50.0 * (1.0 - Math.cos(elongation * DEG2RAD));
        boolean isWaxing = elongation < 180.0;
        double ageDays = phaseFraction * SYNODIC_MONTH;
        double daysToFull = ((0.5 - phaseFraction + 1.0) % 1.0) * SYNODIC_MONTH;
        double daysToNew = ((1.0 - phaseFraction) % 1.0) * SYNODIC_MONTH;
        String moonPhaseName = phaseNameFromFraction(phaseFraction);

        String nextMajorLabel = isWaxing ? "NEXT FULL" : "NEXT NEW";
        double nextMajorDays = isWaxing ? daysToFull : daysToNew;
        String nextMajorText = formatCountdown(nextMajorDays);

        // Earth sunlight coverage % (incl. solar disk & refraction band)
        double distAU = sun[4];
        double sunlightCov = 50.0 + 0.14 * (1.0 / distAU);

        Calendar cal = Calendar.getInstance(tz);
        cal.setTimeInMillis(epochMillis);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        long dayStart = cal.getTimeInMillis();

        long[] sunRS = findRiseSetForDay(dayStart, lat, lon, false);
        long[] moonRS = findRiseSetForDay(dayStart, lat, lon, true);
        if (moonRS[0] < 0 || moonRS[1] < 0) {
            long[] nextMoonRS = findRiseSetForDay(dayStart + 86400000L, lat, lon, true);
            if (moonRS[0] < 0) moonRS[0] = nextMoonRS[0];
            if (moonRS[1] < 0) moonRS[1] = nextMoonRS[1];
        }

        double daylightHours;
        if (sunRS[0] > 0 && sunRS[1] > sunRS[0]) {
            daylightHours = (sunRS[1] - sunRS[0]) / 3600000.0;
        } else {
            double cosH0 = (Math.sin(-0.833 * DEG2RAD) - Math.sin(lat * DEG2RAD) * Math.sin(sun[1]))
                         / (Math.cos(lat * DEG2RAD) * Math.cos(sun[1]));
            if (cosH0 <= -1.0) daylightHours = 24.0;
            else if (cosH0 >= 1.0) daylightHours = 0.0;
            else daylightHours = 2.0 * Math.acos(cosH0) * RAD2DEG / 15.0;
        }
        int dlH = (int) Math.floor(daylightHours);
        int dlM = (int) Math.round((daylightHours - dlH) * 60.0);
        if (dlM == 60) { dlH++; dlM = 0; }
        String daylightText = dlH + "h " + String.format(Locale.US, "%02dm", dlM);

        String[] months = {"JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC"};
        Calendar nowCal = Calendar.getInstance(tz);
        nowCal.setTimeInMillis(epochMillis);
        String dateLabel = months[nowCal.get(Calendar.MONTH)] + " "
                + String.format(Locale.US, "%02d", nowCal.get(Calendar.DAY_OF_MONTH));

        String updatedTimeText = formatTime(epochMillis, tz, use24h);
        String tzShort = tzAbbrev(tz, epochMillis);

        return new CelestialSnapshot(
                epochMillis, lat, lon, tz, locationLabel, tzShort,
                illumPct, ageDays, phaseFraction, elongation, isWaxing, moonPhaseName,
                daysToFull, daysToNew, nextMajorLabel, nextMajorText,
                formatTime(moonRS[0], tz, use24h),
                formatTime(moonRS[1], tz, use24h),
                sunLon, sunSidereal, sunDecDeg,
                subsolarLat, subsolarLon,
                isUttarayana, siderealMode, ayanaProgress,
                sunlightCov, daylightHours, daylightText,
                formatTime(sunRS[0], tz, use24h),
                formatTime(sunRS[1], tz, use24h),
                dateLabel, updatedTimeText
        );
    }
}
