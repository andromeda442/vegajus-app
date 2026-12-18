package br.com.vegajus.app;

/** Nome seguro para gravar em Downloads, a partir do que a página informou. */
final class FileNames {

    private static final int LIMIT = 120;

    private FileNames() {}

    static String safe(String name, String extension) {
        String clean = name == null ? "" : name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", " ").replaceAll("\\s+", " ").trim();
        clean = clean.replaceAll("^\\.+", "");
        if (clean.isEmpty()) clean = "arquivo";
        int dot = clean.lastIndexOf('.');
        boolean named = dot > 0 && clean.length() - dot <= 6;
        String suffix = named ? clean.substring(dot) : extension == null ? "" : "." + extension;
        String base = named ? clean.substring(0, dot) : clean;
        return base.substring(0, Math.min(base.length(), LIMIT)).trim() + suffix;
    }
}
