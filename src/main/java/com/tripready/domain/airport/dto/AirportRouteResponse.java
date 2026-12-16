package com.tripready.domain.airport.dto;

import com.tripready.domain.airport.entity.AirportRoute;

import java.time.LocalDateTime;
import java.util.List;

//(카드 출력용 DTO)

public record AirportRouteResponse(
        Long cityId,
        String cityName,
        String mainAirportCode,
        String mainAirportName,
        String arrivalAirportDisplay,      // 예: "도착 공항: 간사이 국제공항 (KIX)"
        List<RouteItem> routes,
        LocalDateTime lastSyncedAt
) {
    public record RouteItem(
            String depAirportCode,
            String depAirportName,
            String arrAirportCode,
            boolean direct,
            Integer avgFlightMinutes,
            String formattedFlightTime,    // 예: "약 1시간 50분"
            String displayText,            // 예: "인천 (ICN) 직항 · 약 1시간 50분"
            LocalDateTime lastConfirmedAt
    ) {
        public static RouteItem from(AirportRoute route) {
            String timeText = formatMinutes(route.getAvgFlightMinutes());
            String routeType = route.isDirect() ? "직항" : "경유";
            String display = String.format("%s (%s) %s · %s",
                    route.getDepAirportName(),
                    route.getDepAirportCode(),
                    routeType,
                    timeText
            );

            return new RouteItem(
                    route.getDepAirportCode(),
                    route.getDepAirportName(),
                    route.getArrAirportCode(),
                    route.isDirect(),
                    route.getAvgFlightMinutes(),
                    timeText,
                    display,
                    route.getLastConfirmedAt()
            );
        }

        private static String formatMinutes(Integer minutes) {
            if (minutes == null || minutes <= 0) {
                return "비행시간 확인 필요";
            }
            int hours = minutes / 60;
            int mins = minutes % 60;
            if (hours == 0) {
                return "약 " + mins + "분";
            }
            if (mins == 0) {
                return "약 " + hours + "시간";
            }
            return "약 " + hours + "시간 " + mins + "분";
        }
    }
}