# The Blood library registers its native methods on this class by name.
-keep class org.bloodlang.ui.BloodView { native <methods>; }

# The Blood library finds both ends of this class by name.
-keep class com.redcart.android.ServerConnection {
    native <methods>;
    static void ask(int, byte[]);
}
