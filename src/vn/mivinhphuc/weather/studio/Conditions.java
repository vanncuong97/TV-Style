package vn.mivinhphuc.weather.studio;

final class Conditions {
    static String label(int code) {
        switch (code) {
            case 0: return "Trời quang";
            case 1: return "Ít mây";
            case 2: return "Có mây";
            case 3: return "Nhiều mây";
            case 45: case 48: return "Sương mù";
            case 51: case 53: case 55: case 56: case 57: return "Mưa phùn";
            case 61: case 63: case 65: case 66: case 67: return "Có mưa";
            case 71: case 73: case 75: case 77: case 85: case 86: return "Có tuyết";
            case 80: case 81: case 82: return "Mưa rào";
            case 95: case 96: case 99: return "Có dông";
            default: return "Chưa rõ";
        }
    }
    static String temperature(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value) || value < -100 || value > 100)
            throw new IllegalArgumentException("Nhiệt độ không hợp lệ");
        return Math.round(value) + "°C";
    }
}
