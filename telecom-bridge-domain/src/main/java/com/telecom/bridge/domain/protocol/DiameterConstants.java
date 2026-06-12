package com.telecom.bridge.domain.protocol;

public final class DiameterConstants {

    public static final int VERSION = 1;
    public static final int HEADER_LENGTH = 20;

    public static final int CMD_CER = 257;
    public static final int CMD_CEA = 257;
    public static final int CMD_CCR = 272;
    public static final int CMD_CCA = 272;
    public static final int CMD_DWR = 280;
    public static final int CMD_DWA = 280;

    public static final int APP_CREDIT_CONTROL = 4;

    public static final int FLAG_REQUEST = 0x80;
    public static final int FLAG_PROXYABLE = 0x40;

    public static final int AVP_RESULT_CODE = 268;
    public static final int AVP_SESSION_ID = 263;
    public static final int AVP_ORIGIN_HOST = 264;
    public static final int AVP_ORIGIN_REALM = 296;
    public static final int AVP_DESTINATION_HOST = 293;
    public static final int AVP_DESTINATION_REALM = 283;
    public static final int AVP_AUTH_APPLICATION_ID = 258;
    public static final int AVP_VENDOR_ID = 266;
    public static final int AVP_PRODUCT_NAME = 269;
    public static final int AVP_CC_REQUEST_TYPE = 416;
    public static final int AVP_CC_REQUEST_NUMBER = 415;
    public static final int AVP_SUBSCRIPTION_ID = 443;
    public static final int AVP_SUBSCRIPTION_ID_TYPE = 450;
    public static final int AVP_SUBSCRIPTION_ID_DATA = 444;
    public static final int AVP_SERVICE_CONTEXT_ID = 461;
    public static final int AVP_REQUESTED_SERVICE_UNIT = 437;
    public static final int AVP_CC_TIME = 420;

    public static final int CC_REQUEST_TYPE_INITIAL = 1;
    public static final int SUBSCRIPTION_ID_TYPE_MSISDN = 0;
    public static final int RESULT_SUCCESS = 2001;

    private DiameterConstants() {
    }
}
