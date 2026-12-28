-keep class com.stwstudio.plantdoctor.FollowUpWorker { *; }
-keepclassmembers class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-dontwarn kotlinx.coroutines.**
