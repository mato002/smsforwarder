-if class com.example.smsforwarder.model.PayloadDetails
-keepnames class com.example.smsforwarder.model.PayloadDetails
-if class com.example.smsforwarder.model.PayloadDetails
-keep class com.example.smsforwarder.model.PayloadDetailsJsonAdapter {
    public <init>(com.squareup.moshi.Moshi);
}
-if class com.example.smsforwarder.model.PayloadDetails
-keepnames class kotlin.jvm.internal.DefaultConstructorMarker
-if class com.example.smsforwarder.model.PayloadDetails
-keepclassmembers class com.example.smsforwarder.model.PayloadDetails {
    public synthetic <init>(java.lang.String,java.lang.String,int,kotlin.jvm.internal.DefaultConstructorMarker);
}
