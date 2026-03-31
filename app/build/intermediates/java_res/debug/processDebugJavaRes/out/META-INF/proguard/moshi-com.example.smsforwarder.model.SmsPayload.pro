-if class com.example.smsforwarder.model.SmsPayload
-keepnames class com.example.smsforwarder.model.SmsPayload
-if class com.example.smsforwarder.model.SmsPayload
-keep class com.example.smsforwarder.model.SmsPayloadJsonAdapter {
    public <init>(com.squareup.moshi.Moshi);
}
-if class com.example.smsforwarder.model.SmsPayload
-keepnames class kotlin.jvm.internal.DefaultConstructorMarker
-if class com.example.smsforwarder.model.SmsPayload
-keepclassmembers class com.example.smsforwarder.model.SmsPayload {
    public synthetic <init>(java.lang.String,java.lang.String,java.lang.String,java.lang.String,java.lang.Double,java.lang.String,java.lang.String,java.lang.String,java.lang.String,com.example.smsforwarder.model.PayloadDetails,int,kotlin.jvm.internal.DefaultConstructorMarker);
}
