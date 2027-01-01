package com.bookloop.config.shipping;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.HashMap;
import java.util.Map;

@Getter
@Setter
@ConfigurationProperties(prefix = "shipping")
public class ShippingProperties {

    /** Giao hỏng tới lần thứ mấy thì tự chuyển hoàn hàng */
    private int maxDeliveryAttempts = 3;

    private Sync sync = new Sync();

    /** Khóa là mã hãng (ShippingCarrier.maCode), viết hoa hay thường đều được */
    private Map<String, Carrier> carriers = new HashMap<>();

    public Carrier carrier(String maCode) {
        if (maCode == null) {
            return null;
        }
        for (Map.Entry<String, Carrier> e : carriers.entrySet()) {
            if (e.getKey().equalsIgnoreCase(maCode.trim())) {
                return e.getValue();
            }
        }
        return null;
    }

    @Getter
    @Setter
    public static class Sync {
        /**
         * portal: hãng tự cập nhật ở /shipping/{maCode}
         * simulator: tự chạy trạng thái để demo, đừng bật chung với portal
         * rest: gọi API thật của hãng
         * Giá trị đang dùng nằm trong application.properties, simulator ở đây chỉ là mặc định.
         */
        private String provider = "simulator";
        private boolean pollingEnabled = true;
        private long pollingIntervalMs = 60_000;
        private int batchSize = 100;
    }

    @Getter
    @Setter
    public static class Carrier {
        private String baseUrl;
        private String apiToken;
        /** Tên header chứa token của hãng */
        private String tokenHeader = "Token";

        private String createPath = "/orders";
        /** Chỗ cần mã vận đơn thì viết {maVanDon} */
        private String trackPath = "/orders/{maVanDon}";
        /** Mã vận đơn nằm ở đâu trong JSON trả về khi tạo đơn */
        private String trackingCodePointer = "/data/order_code";
        /** Trạng thái và ghi chú nằm ở đâu trong JSON tra cứu */
        private String statusPointer = "/data/status";
        private String notePointer = "/data/note";

        /** Hãng nào đặt tên trạng thái khác thì khai thêm ở đây */
        private Map<String, String> statusMap = new HashMap<>();
    }
}
