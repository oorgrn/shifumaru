<%@ page contentType="text/html; charset=UTF-8"
         pageEncoding="UTF-8"
         import="java.time.LocalDate,java.util.List,java.util.Map,com.shifumaru.model.ScheduleSlotEntry" %>
<!DOCTYPE html>
<html lang="ja">
<head>
    <meta charset="UTF-8">
    <title>確定済みシフト</title>
</head>
<body>
    <h1>シフマル</h1>
    <h2>${scheduleStatus == 'DRAFT' ? 'シフト案の確認' : '確定済みシフト'}</h2>
    <p>対象期間：${periodStart} ～ ${periodEnd}</p>
    <%
if ("ADMIN".equals(session.getAttribute("role"))
        && "CONFIRMED".equals(request.getAttribute("scheduleStatus"))
        && request.getAttribute("scheduleId") != null) {
%>
<form action="${pageContext.request.contextPath}/admin/schedules/delete"
      method="post"
      onsubmit="return confirm('この確定済みシフトと勤務データを削除します。よろしいですか？');">
    <input type="hidden" name="scheduleId" value="${scheduleId}">
    <input type="hidden" name="deleteConfirmed" value="true">
    <button type="submit">この確定済みシフトを削除</button>
</form>
<%
}
%>
    <p>
    <span style="background-color:#40e040;">通し</span>
    <span style="background-color:#40c8e8;">早番</span>
    <span style="background-color:#ffc040;">中番</span>
    <span style="background-color:#fff040;">遅番</span>
</p>
<pre>${templateText}</pre>
<%
List<LocalDate> calendarDates =
        (List<LocalDate>) request.getAttribute("calendarDates");
Map<LocalDate, List<ScheduleSlotEntry>> scheduleSlots =
        (Map<LocalDate, List<ScheduleSlotEntry>>)
                request.getAttribute("scheduleSlots");
Map<LocalDate, String> dayNotes =
(Map<LocalDate, String>) request.getAttribute("dayNotes");

Map<LocalDate, List<String>> coverageShortages =
(Map<LocalDate, List<String>>)
        request.getAttribute("coverageShortages");

if (dayNotes == null) {
dayNotes = Map.of();
}
if (coverageShortages == null) {
coverageShortages = Map.of();
}
if (calendarDates == null || calendarDates.isEmpty()) {
%>
    <p>表示できる確定済みシフトはありません。</p>
<%
} else {
    String[] weekdays = {"月", "火", "水", "木", "金", "土", "日"};
%>
    <div style="overflow-x: auto;">
        <table border="1">
            <tr>
<%
    for (LocalDate date : calendarDates) {
        int dayOfWeek = date.getDayOfWeek().getValue();
        String headerColor = "#ffffff";

        if (dayOfWeek == 6) {
            headerColor = "#40c8e8";
        } else if (dayOfWeek == 7) {
            headerColor = "#ff6666";
        }
%>
                <th style="background-color:<%= headerColor %>; min-width:145px;">
                    <%= date.getMonthValue() %>/<%= date.getDayOfMonth() %><br>
                    <%= weekdays[dayOfWeek - 1] %>
                    <%
                      String note = dayNotes.getOrDefault(date, "");
                      if (!note.isBlank()) {
                    %>
                <br><small>メモ：<%= escapeHtml(note) %></small>
<%
}
%>
                </th>
<%
    }
%>
            </tr>
            <tr>
<%
    for (LocalDate date : calendarDates) {
        List<ScheduleSlotEntry> slots = scheduleSlots.get(date);
%>
                <td style="vertical-align:top; min-width:145px;">
<%
        if (slots != null) {
            for (ScheduleSlotEntry slot : slots) {
                String typeLabel = switch (slot.shiftType()) {
                    case "FULL" -> "通し";
                    case "EARLY" -> "早番";
                    case "MIDDLE" -> "中番";
                    case "LATE" -> "遅番";
                    case "CUSTOM" -> "時間指定";
                    default -> "不明";
                };

                String typeColor = switch (slot.shiftType()) {
                case "FULL" -> "#40e040";
                case "EARLY" -> "#40c8e8";
                case "MIDDLE" -> "#ffc040";
                case "LATE" -> "#fff040";
                default -> "#eeeeee";
            };

            String contentColor = slot.shortage() ? "#ff3333" : "#ffffff";
            %>
                <div style="display:flex; margin:3px;">
                    <span style="border:1px solid #555; padding:4px;
                                 background-color:<%= typeColor %>; min-width:35px;">
                        [<%= typeLabel %>]
                    </span>
                    <span style="border:1px solid #555; padding:4px; flex:1;
                                 background-color:<%= contentColor %>;">
            <%
            if (slot.shortage()) {
            %>
                        人員不足
            <%
            } else {
            %>
                        <%= slot.displayName() %>
            <%
            }

            if (slot.startTime() != null && slot.endTime() != null) {
            %>
                        <br><%= slot.startTime() %>～<%= slot.endTime() %>
            <%
            }
            %>
                    </span>
                </div>
            <%
            }
        }
%>
<%
          List<String> dayShortages = coverageShortages.get(date);
          if (dayShortages != null) {
              for (String shortage : dayShortages) {
%>
                    <div style="background-color:#ff3333; border:1px solid #555; padding:4px; margin:3px;">
                        人員不足：<%= escapeHtml(shortage) %>
                    </div>
<%
    }
}
%>
                </td>
<%
    }
%>
            </tr>
        </table>
    </div>
<%
}
%>
<%
if ("ADMIN".equals(session.getAttribute("role"))
        && "DRAFT".equals(request.getAttribute("scheduleStatus"))
        && request.getAttribute("scheduleId") != null) {
%>
    <p>
        <a href="${pageContext.request.contextPath}/admin/schedules?scheduleId=${scheduleId}">
            下書きの編集に戻る
        </a>
    </p>
<%
}
%>
    <p>
        <a href="${pageContext.request.contextPath}/dashboard">
            ダッシュボードへ戻る
        </a>
    </p>
    
   <%!
    private String escapeHtml(String value) {
    if (value == null) {
        return "";
    }
    return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
}
%>
</body>
</html>