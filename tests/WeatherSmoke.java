package vn.mivinhphuc.weather.studio;
class WeatherSmoke {
    private static void eq(String expected, String actual) {
        if (!expected.equals(actual)) throw new AssertionError(actual);
    }
    public static void main(String[] args) {
        eq("18°C", Conditions.temperature(17.9));
        eq("-2°C", Conditions.temperature(-2.3));
        String[] labels = {"Trời quang", "Có mây", "Sương mù", "Mưa phùn",
                "Có mưa", "Có tuyết", "Mưa rào", "Có dông", "Chưa rõ"};
        int[] codes = {0, 2, 45, 51, 63, 75, 80, 95, -1};
        for (int i = 0; i < labels.length; i++) eq(labels[i], Conditions.label(codes[i]));
        for (double t : new double[] {Double.NaN, Double.POSITIVE_INFINITY, 102}) {
            try { Conditions.temperature(t); throw new AssertionError("Unexpected valid number"); }
            catch (IllegalArgumentException ok) { }
        }
        System.out.println("PASS: Vietnamese conditions, temperature rounding and invalid data rejection");
    }
}
