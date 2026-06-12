package com.telecom.bridge.infrastructure.diameter;

import com.telecom.bridge.domain.model.ChargeRequest;
import com.telecom.bridge.domain.protocol.Avp;
import com.telecom.bridge.domain.protocol.DiameterConstants;
import com.telecom.bridge.domain.protocol.DiameterHeader;
import com.telecom.bridge.domain.protocol.DiameterMessage;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class DiameterMessageFactory {

    private final String originHost;
    private final String originRealm;
    private final String destinationHost;
    private final String destinationRealm;
    private final String productName;

    public DiameterMessageFactory(
            String originHost,
            String originRealm,
            String destinationHost,
            String destinationRealm,
            String productName
    ) {
        this.originHost = originHost;
        this.originRealm = originRealm;
        this.destinationHost = destinationHost;
        this.destinationRealm = destinationRealm;
        this.productName = productName;
    }

    public DiameterMessage createCer(long hopByHopId, long endToEndId) {
        List<Avp> avps = baseIdentityAvps();
        avps.add(Avp.unsigned32(DiameterConstants.AVP_VENDOR_ID, 0));
        avps.add(Avp.unsigned32(DiameterConstants.AVP_AUTH_APPLICATION_ID, DiameterConstants.APP_CREDIT_CONTROL));
        avps.add(Avp.utf8String(DiameterConstants.AVP_PRODUCT_NAME, productName));

        return buildRequest(DiameterConstants.CMD_CER, 0, hopByHopId, endToEndId, avps);
    }

    public DiameterMessage createDwr(long hopByHopId, long endToEndId) {
        return buildRequest(DiameterConstants.CMD_DWR, 0, hopByHopId, endToEndId, baseIdentityAvps());
    }

    public DiameterMessage createDwa(long hopByHopId, long endToEndId) {
        List<Avp> avps = baseIdentityAvps();
        avps.add(Avp.unsigned32(DiameterConstants.AVP_RESULT_CODE, DiameterConstants.RESULT_SUCCESS));
        return buildAnswer(DiameterConstants.CMD_DWA, 0, hopByHopId, endToEndId, avps);
    }

    public DiameterMessage createCcr(ChargeRequest request, long hopByHopId, long endToEndId, int requestNumber) {
        String sessionId = originHost + ";" + UUID.randomUUID();

        List<Avp> avps = new ArrayList<>();
        avps.add(Avp.utf8String(DiameterConstants.AVP_SESSION_ID, sessionId));
        avps.addAll(baseIdentityAvps());
        avps.add(Avp.utf8String(DiameterConstants.AVP_DESTINATION_REALM, destinationRealm));
        avps.add(Avp.utf8String(DiameterConstants.AVP_DESTINATION_HOST, destinationHost));
        avps.add(Avp.unsigned32(DiameterConstants.AVP_AUTH_APPLICATION_ID, DiameterConstants.APP_CREDIT_CONTROL));
        avps.add(Avp.utf8String(DiameterConstants.AVP_SERVICE_CONTEXT_ID, request.serviceContextId()));
        avps.add(Avp.unsigned32(DiameterConstants.AVP_CC_REQUEST_TYPE, DiameterConstants.CC_REQUEST_TYPE_INITIAL));
        avps.add(Avp.unsigned32(DiameterConstants.AVP_CC_REQUEST_NUMBER, requestNumber));

        Avp subscriptionId = Avp.grouped(
                DiameterConstants.AVP_SUBSCRIPTION_ID,
                Avp.unsigned32(DiameterConstants.AVP_SUBSCRIPTION_ID_TYPE, DiameterConstants.SUBSCRIPTION_ID_TYPE_MSISDN),
                Avp.utf8String(DiameterConstants.AVP_SUBSCRIPTION_ID_DATA, request.msisdn())
        );
        avps.add(subscriptionId);

        Avp requestedServiceUnit = Avp.grouped(
                DiameterConstants.AVP_REQUESTED_SERVICE_UNIT,
                Avp.unsigned32(DiameterConstants.AVP_CC_TIME, request.requestedUnits())
        );
        avps.add(requestedServiceUnit);

        return buildRequest(
                DiameterConstants.CMD_CCR,
                DiameterConstants.APP_CREDIT_CONTROL,
                hopByHopId,
                endToEndId,
                avps
        );
    }

    public DiameterMessage createCca(long hopByHopId, long endToEndId, String sessionId) {
        List<Avp> avps = new ArrayList<>();
        avps.add(Avp.utf8String(DiameterConstants.AVP_SESSION_ID, sessionId));
        avps.addAll(baseIdentityAvps());
        avps.add(Avp.unsigned32(DiameterConstants.AVP_RESULT_CODE, DiameterConstants.RESULT_SUCCESS));
        avps.add(Avp.unsigned32(DiameterConstants.AVP_CC_REQUEST_TYPE, DiameterConstants.CC_REQUEST_TYPE_INITIAL));
        avps.add(Avp.unsigned32(DiameterConstants.AVP_CC_REQUEST_NUMBER, 0));

        return buildAnswer(
                DiameterConstants.CMD_CCA,
                DiameterConstants.APP_CREDIT_CONTROL,
                hopByHopId,
                endToEndId,
                avps
        );
    }

    private List<Avp> baseIdentityAvps() {
        List<Avp> avps = new ArrayList<>();
        avps.add(Avp.utf8String(DiameterConstants.AVP_ORIGIN_HOST, originHost));
        avps.add(Avp.utf8String(DiameterConstants.AVP_ORIGIN_REALM, originRealm));
        return avps;
    }

    private DiameterMessage buildRequest(int commandCode, int applicationId, long hopByHopId, long endToEndId, List<Avp> avps) {
        DiameterMessage message = DiameterMessage.builder()
                .header(new DiameterHeader(
                        DiameterConstants.VERSION,
                        0,
                        DiameterConstants.FLAG_REQUEST | DiameterConstants.FLAG_PROXYABLE,
                        commandCode,
                        applicationId,
                        hopByHopId,
                        endToEndId
                ))
                .avps(avps)
                .build();

        DiameterHeader header = DiameterHeader.of(
                commandCode,
                DiameterConstants.FLAG_REQUEST | DiameterConstants.FLAG_PROXYABLE,
                applicationId,
                hopByHopId,
                endToEndId,
                message.totalLength()
        );

        return new DiameterMessage(header, avps);
    }

    private DiameterMessage buildAnswer(int commandCode, int applicationId, long hopByHopId, long endToEndId, List<Avp> avps) {
        DiameterMessage message = DiameterMessage.builder()
                .header(new DiameterHeader(
                        DiameterConstants.VERSION,
                        0,
                        0,
                        commandCode,
                        applicationId,
                        hopByHopId,
                        endToEndId
                ))
                .avps(avps)
                .build();

        DiameterHeader header = DiameterHeader.of(
                commandCode,
                0,
                applicationId,
                hopByHopId,
                endToEndId,
                message.totalLength()
        );

        return new DiameterMessage(header, avps);
    }

    public static int readUnsigned32(Avp avp) {
        byte[] data = avp.data();
        if (data.length < 4) {
            throw new IllegalArgumentException("AVP data too short for Unsigned32");
        }
        return ((data[0] & 0xFF) << 24) | ((data[1] & 0xFF) << 16) | ((data[2] & 0xFF) << 8) | (data[3] & 0xFF);
    }

    public static String readUtf8(Avp avp) {
        return new String(avp.data(), StandardCharsets.UTF_8);
    }
}
