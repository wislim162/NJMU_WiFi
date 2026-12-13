package local.njmu.wifi;

enum Provider {
    MOBILE("中国移动", "@cmcc"),
    UNICOM("中国联通", "@cucc"),
    TELECOM("中国电信", "@ctcc"),
    CAMPUS("校园网", "@internet");

    final String label;
    final String suffix;

    Provider(String label, String suffix) {
        this.label = label;
        this.suffix = suffix;
    }

    static Provider saved(String suffix) {
        for (Provider p : values()) {
            if (p.suffix.equalsIgnoreCase(suffix)) return p;
        }
        // Versions through 1.1 supported China Mobile only.
        return MOBILE;
    }

    String account(String input) {
        String name = input.trim();
        int at = name.indexOf('@');
        if (at >= 0) {
            if (!suffix.equalsIgnoreCase(name.substring(at))) {
                throw new IllegalArgumentException("账号后缀与选项不符，请检查运营商或只填学号");
            }
            name = name.substring(0, at);
        }
        if (name.isEmpty() || name.matches("(?s).*\\s.*")) {
            throw new IllegalArgumentException("请填写不含空格的校园网账号");
        }
        return name;
    }

    String loginName(String input) {
        // v1.1 might have stored an explicit @cmcc. New records store the base ID.
        String name = input.trim();
        if (name.matches("(?i)[^@]+@cmcc")) name = name.substring(0, name.indexOf('@'));
        return account(name) + suffix;
    }
}
