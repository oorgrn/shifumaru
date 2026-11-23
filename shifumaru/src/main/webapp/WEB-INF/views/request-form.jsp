<%@ page contentType="text/html; charset=UTF-8"
         pageEncoding="UTF-8"
         import="java.time.LocalDate,java.util.List,java.util.Map,com.shifumaru.model.ShiftRequestEntry" %>
<!DOCTYPE html>
<html lang="ja">
<head>
    <meta charset="UTF-8">
    <title>シフマル 希望入力</title>
</head>
<body>
    <h1>シフマル</h1>
    <h2>シフト希望を入力</h2>
    <p>${openPeriodInfo}</p>

<%
List<LocalDate> workDates =
        (List<LocalDate>) request.getAttribute("workDates");
Map<LocalDate, ShiftRequestEntry> savedRequests =
        (Map<LocalDate, ShiftRequestEntry>)
                request.getAttribute("savedRequests");

if (workDates == null || workDates.isEmpty()) {
%>
    <p>受付中の期間がありません。</p>
<%
} else {
    String[] weekdays = {"月", "火", "水", "木", "金", "土", "日"};
%>
    <p>初期値は「休み」です。出勤できる日は希望内容を変更してください。</p>

    <form action="${pageContext.request.contextPath}/requests" method="post">
        <table border="1">
            <tr>
                <th>日付</th>
                <th>希望内容</th>
                <th>時間指定</th>
            </tr>

<%
    for (LocalDate date : workDates) {
        ShiftRequestEntry saved = savedRequests.get(date);

        String selected =
                saved == null ? "OFF" : saved.preferenceType();

        String startValue =
                saved == null || saved.startTime() == null
                        ? "" : saved.startTime().toString();

        String endValue =
                saved == null || saved.endTime() == null
                        ? "" : saved.endTime().toString();

        boolean custom = "CUSTOM".equals(selected);
%>
            <tr class="request-row">
                <td>
                    <%= date %>（<%= weekdays[date.getDayOfWeek().getValue() - 1] %>）
                    <input type="hidden" name="date" value="<%= date %>">
                </td>
                <td>
                    <select name="preference" class="preference" required>
                        <option value="OFF" <%= "OFF".equals(selected) ? "selected" : "" %>>休み</option>
                        <option value="FULL" <%= "FULL".equals(selected) ? "selected" : "" %>>終日OK</option>
                        <option value="CUSTOM" <%= "CUSTOM".equals(selected) ? "selected" : "" %>>時間指定</option>
                    </select>
                </td>
                <td>
                    <div class="custom-time"
                         style="<%= custom ? "" : "display:none;" %>">
                        <input name="customStart" class="custom-start"
                               type="time" step="600" value="<%= startValue %>"
                               <%= custom ? "required" : "" %>>
                        ～
                        <input name="customEnd" class="custom-end"
                               type="time" step="600" value="<%= endValue %>"
                               <%= custom ? "required" : "" %>>
                    </div>
                </td>
            </tr>
<%
    }
%>
        </table>

        <p><button type="submit">希望をまとめて登録</button></p>
    </form>
<%
}
%>

<script>
document.querySelectorAll(".request-row").forEach(function (row) {
    const preference = row.querySelector(".preference");
    const customTime = row.querySelector(".custom-time");
    const start = row.querySelector(".custom-start");
    const end = row.querySelector(".custom-end");

    function updateCustomTime() {
        const isCustom = preference.value === "CUSTOM";
        customTime.style.display = isCustom ? "" : "none";
        start.required = isCustom;
        end.required = isCustom;
    }

    preference.addEventListener("change", updateCustomTime);
    updateCustomTime();
});
</script>
</body>
</html>