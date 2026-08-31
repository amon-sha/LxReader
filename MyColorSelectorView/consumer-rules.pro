# Keep the constructors of all custom Views in the library
# so that they can be inflated from XML.
-keepclasseswithmembers class io.gitlab.coolreader_ng.mycolorselectorview.MyColorSelectorView extends android.view.View {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}
