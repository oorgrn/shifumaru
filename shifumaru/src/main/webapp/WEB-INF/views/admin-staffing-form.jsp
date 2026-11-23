<%@ page contentType="text/html; charset=UTF-8"
         pageEncoding="UTF-8"
         import="java.time.LocalDate,java.util.List,java.util.Map,java.util.Set,java.util.ArrayList,com.shifumaru.model.StaffingCoverageEntry" %>
<!DOCTYPE html>
<html lang="ja">
<head>
    <meta charset="UTF-8">
    <title>時間帯ごとの必要人数</title>
</head>
<body>
    <h1>シフマル</h1>
    <form action="${pageContext.request.contextPath}/dashboard" method="get">
        <button type="submit">管理者ホームへ戻る</button>
    </form>
    <h2>時間帯ごとの必要人数</h2>
    <p>受付期間：${periodStart} ～ ${periodEnd}</p>
    <p>初期値は平日2人・土日4人、リーダー1人、9:30～20:30です。</p>

<%
List<LocalDate> workDates =
        (List<LocalDate>) request.getAttribute("workDates");
List<StaffingCoverageEntry> coverageIntervals =
        (List<StaffingCoverageEntry>)
                request.getAttribute("coverageIntervals");
Map<LocalDate, String> dayNotes =
        (Map<LocalDate, String>) request.getAttribute("dayNotes");
Set<LocalDate> customShiftDates =
(Set<LocalDate>) request.getAttribute("customShiftDates");

if (customShiftDates == null) {
customShiftDates = Set.of();
}

if (coverageIntervals == null) {
    coverageIntervals = List.of();
}
if (dayNotes == null) {
    dayNotes = Map.of();
}

if (workDates == null || workDates.isEmpty()) {
%>
    <p>${periodError}</p>
<%
} else {
    String[] weekdays = {"月", "火", "水", "木", "金", "土", "日"};
%>
    <form action="${pageContext.request.contextPath}/admin/staffing"
          method="post">
        <table border="1">
            <tr>
                <th>時間帯</th>
                <th>開始</th>
                <th>終了</th>
                <th>必要スタッフ人数</th>
                <th>必要リーダー人数</th>
                <th>操作</th>
            </tr>

<%
    for (LocalDate date : workDates) {
        List<StaffingCoverageEntry> dayIntervals = new ArrayList<>();

        for (StaffingCoverageEntry entry : coverageIntervals) {
            if (entry.workDate().equals(date)) {
                dayIntervals.add(entry);
            }
        }

        String note = dayNotes.getOrDefault(date, "");
        boolean weekend = date.getDayOfWeek().getValue() >= 6;
        String startDefault = "09:30";
        String endDefault = "20:30";
        int countDefault = weekend ? 4 : 2;
%>
            <tbody>
                <tr>
                    <td colspan="6">
                        <strong>
                            <%= date %>（<%= weekdays[date.getDayOfWeek().getValue() - 1] %>）
                        </strong>
                        メモ：
                        <input type="hidden" name="noteDate" value="<%= date %>">
                        <input type="text" name="dayNote"
                               value="<%= escapeHtml(note) %>"
                               maxlength="200"
                               placeholder="例：設営日・初日・撤去日">
                        <label>
   						 <input type="checkbox" name="customShiftDate"
          				  value="<%= date %>"
          		          <%= customShiftDates.contains(date) ? "checked" : "" %>>
    						  設定した時間をそのまま勤務時間にする
</label>
                    </td>
                </tr>

<%
        if (dayIntervals.isEmpty()) {
%>
                <tr>
                    <td>
                        基本の時間帯
                        <input type="hidden" name="coverageId" value="0">
                        <input type="hidden" name="workDate" value="<%= date %>">
                    </td>
                    <td><input type="time" name="startTime" step="600"
                               value="<%= startDefault %>" required></td>
                    <td><input type="time" name="endTime" step="600"
                               value="<%= endDefault %>" required></td>
                    <td><input type="number" name="requiredCount"
                               min="0" value="<%= countDefault %>" required></td>
                    <td><input type="number" name="requiredLeaderCount"
                               min="0" value="1" required></td>
                    <td>基本設定</td>
                </tr>
<%
        } else {
            for (StaffingCoverageEntry entry : dayIntervals) {
%>
                <tr>
                    <td>
                        必要な時間帯
                        <input type="hidden" name="coverageId"
                               value="<%= entry.id() %>">
                        <input type="hidden" name="workDate"
                               value="<%= date %>">
                    </td>
                    <td><input type="time" name="startTime" step="600"
                               value="<%= entry.startTime() %>" required></td>
                    <td><input type="time" name="endTime" step="600"
                               value="<%= entry.endTime() %>" required></td>
                    <td><input type="number" name="requiredCount"
                               min="0" value="<%= entry.requiredCount() %>" required></td>
                    <td><input type="number" name="requiredLeaderCount"
                               min="0" value="<%= entry.requiredLeaderCount() %>" required></td>
                    <td>
                        <button type="submit" name="deleteCoverageId"
                                value="<%= entry.id() %>" formnovalidate>
                            この時間帯を削除
                        </button>
                    </td>
                </tr>
<%
            }
        }
%>
                <tr>
                    <td colspan="6">
                        <button type="button" class="add-interval"
                                data-date="<%= date %>">
                            この日に時間帯を追加
                        </button>
                    </td>
                </tr>
            </tbody>
<%
    }
%>
        </table>

        <p><button type="submit">一覧をまとめて保存</button></p>
    </form>
<%
}
%>

<template id="intervalRowTemplate">
    <tr>
        <td>
            追加時間帯
            <input type="hidden" name="coverageId" value="0">
            <input type="hidden" name="workDate" class="new-work-date">
        </td>
        <td><input type="time" name="startTime" step="600" required></td>
        <td><input type="time" name="endTime" step="600" required></td>
        <td><input type="number" name="requiredCount"
                   min="0" required></td>
        <td><input type="number" name="requiredLeaderCount"
                   min="0" value="0" required></td>
        <td>
            <button type="button" class="remove-new-interval">
                この行を取り消す
            </button>
        </td>
    </tr>
</template>

<script>
const rowTemplate = document.getElementById("intervalRowTemplate");

document.querySelectorAll(".add-interval").forEach(function (button) {
    button.addEventListener("click", function () {
        const newRow =
                rowTemplate.content.firstElementChild.cloneNode(true);
        newRow.querySelector(".new-work-date").value =
                button.dataset.date;

        button.closest("tr").before(newRow);
    });
});

document.addEventListener("click", function (event) {
    if (event.target.classList.contains("remove-new-interval")) {
        event.target.closest("tr").remove();
    }
});
</script>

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