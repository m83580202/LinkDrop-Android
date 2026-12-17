package com.linkdrop.mobile;
import java.net.URI;
import java.util.Locale;
import java.util.regex.Pattern;
final class DownloadSpec {
    private static final Pattern URL = Pattern.compile("https?://[^\\s<>\\\"]+", Pattern.CASE_INSENSITIVE);
    static String extract(String input) {
        if (input == null) return null;
        var m = URL.matcher(input.trim());
        while (m.find()) {
            String u = m.group().replaceAll("[),.;!?]+$", "");
            if (platform(u) != null) return u;
        }
        return null;
    }
    static String platform(String url) {
        try {
            URI uri = URI.create(url); String host = uri.getHost();
            if (host == null || uri.getUserInfo() != null || !("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))) return null;
            host = host.toLowerCase(Locale.ROOT);
            if (hostMatches(host,"youtube.com") || hostMatches(host,"youtu.be")) return "YouTube";
            if (hostMatches(host,"instagram.com")) return "Instagram";
            if (hostMatches(host,"vk.com") || hostMatches(host,"vkvideo.ru")) return "VK Видео";
            if (hostMatches(host,"rutube.ru")) return "Rutube";
            if (hostMatches(host,"kinopoisk.ru")) return "Кинопоиск";
        } catch (IllegalArgumentException ignored) {}
        return null;
    }
    private static boolean hostMatches(String host,String domain) { return host.equals(domain) || host.endsWith("."+domain); }
    static String format(int height) {
        String lim = height > 0 ? "[height<="+height+"]" : "";
        return "bv[ext=mp4]"+lim+"+ba[ext=m4a]/b[ext=mp4]"+lim;
    }
    static boolean validProxy(String value) {
        if (value.isEmpty()) return true;
        try { URI u=URI.create(value); return u.getHost()!=null && u.getPort()>0 && u.getPort()<=65535 && ("http".equalsIgnoreCase(u.getScheme())||"https".equalsIgnoreCase(u.getScheme())||"socks5".equalsIgnoreCase(u.getScheme())||"socks5h".equalsIgnoreCase(u.getScheme())) && (u.getPath()==null||u.getPath().isEmpty()) && u.getQuery()==null && u.getFragment()==null; } catch(Exception e){return false;}
    }
}
