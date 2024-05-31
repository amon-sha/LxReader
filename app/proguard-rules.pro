# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile


# below are the classes and fields used on the JNI side.

-keep enum io.gitlab.coolreader_ng.project_s.DocumentFormat {
    public static io.gitlab.coolreader_ng.project_s.DocumentFormat byId(int);
}

-keep enum io.gitlab.coolreader_ng.project_s.CREngineNGBinding$FontFamily {
    int code;
}

-keep interface io.gitlab.coolreader_ng.project_s.DocViewCallback {
    *;
}

-keepclassmembers class * implements io.gitlab.coolreader_ng.project_s.DocViewCallback {
    void onLoadFileStart(java.lang.String);
    java.lang.String onLoadFileFormatDetected(io.gitlab.coolreader_ng.project_s.DocumentFormat);
    void onLoadFileEnd();
    void onLoadFileFirstPagesReady();
    boolean onLoadFileProgress(int);
    void onFormatStart();
    void onFormatEnd();
    boolean onFormatProgress(int);
    boolean onExportProgress(int);
    void onLoadFileError(java.lang.String);
    void onExternalLink(java.lang.String, java.lang.String);
    void onImageCacheClear();
    boolean onRequestReload();
}

-keep public class io.gitlab.coolreader_ng.project_s.CREngineNGBinding {
    native <methods>;
    byte[] loadHyphDictData(java.lang.String);
    static java.util.ArrayList getArchiveItems(java.lang.String);
}

-keep public class io.gitlab.coolreader_ng.project_s.LVDocViewWrapper {
    native <methods>;
    private io.gitlab.coolreader_ng.project_s.DocViewCallback jni_docviewCallback;
}

-keep class io.gitlab.coolreader_ng.project_s.FileInfo {
    long size;
    long arcSize;
    long packSize;
    boolean isArchive;
    java.lang.String fingerprint;
    java.lang.String archiveName;
    java.lang.String pathName;
    java.lang.String dirPath;
    java.lang.String fileName;
}

-keep class io.gitlab.coolreader_ng.project_s.BookInfo {
    io.gitlab.coolreader_ng.project_s.FileInfo fileInfo;
    java.lang.String title;
    java.util.Set authors;
    java.lang.String series;
    java.lang.Integer seriesNumber;
    java.lang.String language;
    java.util.Set keywords;
    java.lang.String description;
    io.gitlab.coolreader_ng.project_s.DocumentFormat format;
}

-keep class io.gitlab.coolreader_ng.project_s.Bookmark {
    <init>();
    <init>(io.gitlab.coolreader_ng.project_s.Bookmark);
    java.lang.String startPos;
    java.lang.String endPos;
    java.lang.String titleText;
    java.lang.String posText;
    java.lang.String commentText;
    int percent;
    int type;
    long timeStamp;
}

-keep class io.gitlab.coolreader_ng.project_s.PositionProperties {
    <init>();
    <init>(io.gitlab.coolreader_ng.project_s.PositionProperties);
    int x;
    int y;
    int fullHeight;
    int pageHeight;
    int pageWidth;
    int pageNo;
    int pageCount;
    int pageMode;
    int charCount;
    int imageCount;
}

-keep class io.gitlab.coolreader_ng.project_s.LanguageItem {
    java.lang.String name;
    java.lang.String langTag;
}

-keep class io.gitlab.coolreader_ng.project_s.HyphenationDict {
    java.lang.String code;
    int type;
    int resourceId;
    java.lang.String name;
    java.io.File file;
    io.gitlab.coolreader_ng.project_s.LanguageItem[] languages;
    boolean isHidden;
}

-keep class io.gitlab.coolreader_ng.project_s.PageImageCache {
    android.graphics.Bitmap bitmap;
}

-keep class io.gitlab.coolreader_ng.project_s.DocumentTOCItem {
    <init>();
    io.gitlab.coolreader_ng.project_s.DocumentTOCItem addEmptyChild();
    int level;
    int page;
    int percent;
    java.lang.String name;
    java.lang.String path;
}

-keep class io.gitlab.coolreader_ng.project_s.Triplet {
    <methods>;
}

-keep class io.gitlab.coolreader_ng.project_s.Selection {
    android.graphics.Point startHandleWndPos;
    android.graphics.Point endHandleWndPos;
    android.graphics.Point startHandleDocPos;
    android.graphics.Point endHandleDocPos;
    java.lang.String startXPtr;
    java.lang.String endXPtr;
    java.lang.String text;
    java.lang.String chapter;
    int percent;
}

# Settings child fragments:
-keep class io.gitlab.coolreader_ng.project_s.SettingsFragmentGenericFontFamilies { <init>(...); }
-keep class io.gitlab.coolreader_ng.project_s.SettingsFragmentTSAST { <init>(...); }
-keep class io.gitlab.coolreader_ng.project_s.SettingsFragmentTSALT { <init>(...); }
-keep class io.gitlab.coolreader_ng.project_s.SettingsFragmentTSADT { <init>(...); }
-keep class io.gitlab.coolreader_ng.project_s.SettingsFragmentTTS { <init>(...); }
-keep class io.gitlab.coolreader_ng.project_s.SettingsFragmentKeysSP { <init>(...); }
-keep class io.gitlab.coolreader_ng.project_s.SettingsFragmentKeysLP { <init>(...); }
