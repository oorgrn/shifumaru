<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"
         import="java.util.List,com.shifumaru.model.ShiftAssignmentEntry" %>
<!DOCTYPE html>
<html lang="ja">
<head>
    <meta charset="UTF-8">
    <title>シフト案を作成</title>
</head>
<body>
    <h1>シフマル</h1>
    <form action="${pageContext.request.contextPath}/dashboard" method="get">
    <button type="submit">管理者ホームへ戻る</button>
</form>
	<p>
    <a href="${pageContext.request.contextPath}/dashboard#draftSchedules">
        作成中のシフト案一覧を見る
    </a>
</p>
    <h2>シフト案を作成</h2>

    <form action="${pageContext.request.contextPath}/admin/schedules"
          method="post">
        <p>
            <label for="periodStart">対象期間の開始日</label><br>
            <input id="periodStart" name="periodStart" type="date" required>
        </p>

        <p>
            <label for="periodEnd">対象期間の終了日</label><br>
            <input id="periodEnd" name="periodEnd" type="date" required>
        </p>

        <button type="submit">下書きを作成</button>
    </form>
        <h3>作成したシフト案</h3>
    <p>下書き番号：${scheduleId}</p>
    <%
if (request.getAttribute("scheduleId") != null) {
%>
    <p>
        <a href="${pageContext.request.contextPath}/schedule?scheduleId=${scheduleId}">
            表形式で確認する
        </a>
    </p>
<%
}
%>
    <p>状態：${scheduleStatus == 'DRAFT' ? '下書き' : (scheduleStatus == 'CONFIRMED' ? '確定済み' : '')}</p>
    <%
if (request.getAttribute("scheduleId") != null
        && "CONFIRMED".equals(request.getAttribute("scheduleStatus"))) {
%>
<form action="${pageContext.request.contextPath}/admin/schedules/delete"
      method="post"
      onsubmit="return confirm('この確定済みシフトと勤務データを削除します。この操作は元に戻せません。削除しますか？');">
    <input type="hidden" name="scheduleId" value="${scheduleId}">
    <input type="hidden" name="deleteConfirmed" value="true">
    <button type="submit">確定済みシフトを削除</button>
</form>
<%
}
%>
    <p>下書きへ登録した勤務数：${assignedCount}件</p>
    <h3>下書きに登録した勤務</h3>
	<%
List<ShiftAssignmentEntry> editAssignments =
        (List<ShiftAssignmentEntry>) request.getAttribute("assignmentData");

if (editAssignments != null) {
    for (ShiftAssignmentEntry item : editAssignments) {
%>
    <form action="${pageContext.request.contextPath}/admin/schedules/edit"
          method="post">
        <input type="hidden" name="scheduleId" value="${scheduleId}">
        <input type="hidden" name="userId" value="<%= item.userId() %>">
        <input type="hidden" name="workDate" value="<%= item.workDate() %>">

        <p><%= item.workDate() %>　<%= item.displayName() %></p>

        <label>勤務区分</label>
        <select name="shiftType">
            <option value="FULL" <%= "FULL".equals(item.shiftType()) ? "selected" : "" %>>通し</option>
            <option value="EARLY" <%= "EARLY".equals(item.shiftType()) ? "selected" : "" %>>早番</option>
            <option value="MIDDLE" <%= "MIDDLE".equals(item.shiftType()) ? "selected" : "" %>>中番</option>
            <option value="LATE" <%= "LATE".equals(item.shiftType()) ? "selected" : "" %>>遅番</option>
            <option value="CUSTOM" <%= "CUSTOM".equals(item.shiftType()) ? "selected" : "" %>>時間指定</option>
        </select>

        <label>開始</label>
        <input type="time" name="startTime"
               value="<%= item.startTime() %>" required>

        <label>終了</label>
        <input type="time" name="endTime"
               value="<%= item.endTime() %>" required>
		<% if ("DRAFT".equals(request.getAttribute("scheduleStatus"))) { %>
    <button type="submit" name="action" value="delete">この勤務を削除</button>
    <button type="submit">この勤務を変更</button>
<% } %>
    </form>
<%
    }
}
%>
<%
if (request.getAttribute("scheduleId") != null
	&& "DRAFT".equals(request.getAttribute("scheduleStatus"))) {
%>
    <h3>勤務を手動で追加</h3>

    <form action="${pageContext.request.contextPath}/admin/schedules/add"
          method="post">
        <input type="hidden" name="scheduleId" value="${scheduleId}">

        <p>
            <label>スタッフのログインID</label><br>
            <input type="text" name="loginId" required>
        </p>

        <p>
            <label>勤務日</label><br>
            <input type="date" name="workDate"
       min="${periodStart}" max="${periodEnd}" required>
        </p>

        <p>
            <label>勤務区分</label><br>
            <select name="shiftType" required>
                <option value="">選択してください</option>
                <option value="FULL">通し</option>
                <option value="EARLY">早番</option>
                <option value="MIDDLE">中番</option>
                <option value="LATE">遅番</option>
                <option value="CUSTOM">時間指定</option>
            </select>
        </p>

        <p>
            <label>開始時刻</label><br>
            <input type="time" name="startTime" required>
        </p>

        <p>
            <label>終了時刻</label><br>
            <input type="time" name="endTime" required>
        </p>

        <button type="submit">勤務を追加</button>
    </form>
<%
}
%>
	<h3>必要人数の確認</h3>
	<pre>${warningsText}</pre>

    <h3>期間内のスタッフ希望</h3>
    <pre>${entriesText}</pre>
    <%
if (request.getAttribute("scheduleId") != null) {
%>
    <form action="${pageContext.request.contextPath}/admin/schedules/confirm"
          method="post">
        <input type="hidden" name="scheduleId" value="${scheduleId}">
        <button type="submit">このシフト案を確定する</button>
    </form>
<%
}
%>
</body>
</html>