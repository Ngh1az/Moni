package com.example.moni;

import com.google.firebase.auth.FirebaseAuthException;

public final class FirebaseErrorMapper {

    private FirebaseErrorMapper() {}

    public static String toMessage(Exception e) {
        if (e == null) {
            return "Đã xảy ra lỗi không xác định";
        }
        if (e instanceof FirebaseAuthException) {
            String code = ((FirebaseAuthException) e).getErrorCode();
            switch (code) {
                case "ERROR_INVALID_EMAIL":
                    return "Email không hợp lệ";
                case "ERROR_USER_NOT_FOUND":
                    return "Tài khoản không tồn tại";
                case "ERROR_WRONG_PASSWORD":
                    return "Mật khẩu không đúng";
                case "ERROR_EMAIL_ALREADY_IN_USE":
                    return "Email đã được đăng ký";
                case "ERROR_WEAK_PASSWORD":
                    return "Mật khẩu quá yếu (tối thiểu 6 ký tự)";
                case "ERROR_USER_DISABLED":
                    return "Tài khoản đã bị vô hiệu hoá";
                case "ERROR_TOO_MANY_REQUESTS":
                    return "Quá nhiều lần thử. Vui lòng thử lại sau";
                case "ERROR_INVALID_CREDENTIAL":
                case "ERROR_INVALID_LOGIN_CREDENTIALS":
                    return "Email hoặc mật khẩu không đúng";
                case "ERROR_OPERATION_NOT_ALLOWED":
                    return "Phương thức đăng nhập chưa được bật trên Firebase";
                case "ERROR_REQUIRES_RECENT_LOGIN":
                    return "Phiên đăng nhập đã hết hạn. Đăng xuất và đăng nhập lại";
                default:
                    return e.getLocalizedMessage() != null ? e.getLocalizedMessage() : code;
            }
        }
        String raw = e.getLocalizedMessage() != null ? e.getLocalizedMessage() : e.getMessage();
        if (raw == null || raw.trim().isEmpty()) {
            return "Đã xảy ra lỗi. Vui lòng thử lại";
        }
        String lower = raw.toLowerCase();
        if (lower.contains("network") || lower.contains("unable to resolve host")
                || lower.contains("timeout") || lower.contains("failed to connect")) {
            return "Không có kết nối mạng. Vui lòng kiểm tra Internet và thử lại";
        }
        if (lower.contains("canceled") || lower.contains("cancelled")) {
            return "Bạn đã hủy thao tác";
        }
        return raw;
    }
}
