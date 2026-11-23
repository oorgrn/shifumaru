<%@ page contentType="text/html; charset=UTF-8"
         pageEncoding="UTF-8"
         import="java.util.List,com.shifumaru.model.ScheduleDraftEntry" %>
<!DOCTYPE html>
<html lang="ja">
<head>
    <meta charset="UTF-8">
    <title>シフマル 管理者画面</title>
</head>
<body>
    <h1>シフマル</h1>
    <h2>管理者画面</h2>
    <p>ログイン中：${sessionScope.loginId}</p>
    <p><a href="${pageContext.request.contextPath}/admin/templates">勤務時間を設定する</a></p>
	<p><a href="${pageContext.request.contextPath}/admin/periods">受付期間を設定する</a></p>
	<p><a href="${pageContext.request.contextPath}/admin/staffing">必要人数を設定する</a></p>
	<p><a href="${pageContext.request.contextPath}/admin/staff">スタッフを登録する</a></p>
	<p><a href="${pageContext.request.contextPath}/admin/staff-list">登録スタッフ一覧</a></p>
	<p><a href="${pageContext.request.contextPath}/admin/staff/leader">リーダー資格を設定する</a></p>
	<p><a href="${pageContext.request.contextPath}/admin/requests">スタッフの希望を見る</a></p>
	<p><a href="${pageContext.request.contextPath}/admin/request-history">希望の変更履歴を見る</a></p>
	<p><a href="${pageContext.request.contextPath}/admin/schedules">シフト案を作成する</a></p>
	<h3>作成中のシフト案</h3>

<%
List<ScheduleDraftEntry> draftSchedules =
        (List<ScheduleDraftEntry>)
                request.getAttribute("draftSchedules");

if (draftSchedules == null || draftSchedules.isEmpty()) {
%>
    <p>作成中のシフト案はありません。</p>
<%
} else {
%>
    <ul>
<%
    for (ScheduleDraftEntry draft : draftSchedules) {
%>
        <li>
            <a href="<%= request.getContextPath() %>/admin/schedules?scheduleId=<%= draft.id() %>">
                下書き番号：<%= draft.id() %>
                （<%= draft.periodStart() %> ～ <%= draft.periodEnd() %>）
            </a>
            <form action="<%= request.getContextPath() %>/admin/schedules/delete"
      method="post"
      onsubmit="return confirm('この下書きと登録済みの勤務を削除します。よろしいですか？');">
    <input type="hidden" name="scheduleId" value="<%= draft.id() %>">
    <button type="submit">この下書きを削除</button>
</form>
        </li>
<%
    }
%>
    </ul>
<%
}
%>
    <p><a href="${pageContext.request.contextPath}/schedule">確定済みシフトを見る</a></p>
    <form action="${pageContext.request.contextPath}/logout" method="post">
    <button type="submit">ログアウト</button>
	</form>
</body>
</html>