<%@ page contentType="text/html; charset=UTF-8"
         pageEncoding="UTF-8"
         import="java.util.List,com.shifumaru.model.StaffEntry" %>
<!DOCTYPE html>
<html lang="ja">
<head>
    <meta charset="UTF-8">
    <title>スタッフ一覧</title>
</head>
<body>
    <h1>シフマル</h1>
    <form action="${pageContext.request.contextPath}/dashboard" method="get">
    <button type="submit">管理者ホームへ戻る</button>
</form>
    <h2>登録スタッフ一覧</h2>

<%
List<StaffEntry> staffList =
        (List<StaffEntry>) request.getAttribute("staffList");

if (staffList == null || staffList.isEmpty()) {
%>
    <p>登録スタッフはいません。</p>
<%
} else {
%>
    <table border="1">
        <tr>
            <th>スタッフ名</th>
            <th>ログインID</th>
            <th>区分</th>
            <th>操作</th>
        </tr>
<%
    for (StaffEntry staff : staffList) {
%>
        <tr>
            <td><%= escapeHtml(staff.displayName()) %></td>
            <td><%= escapeHtml(staff.loginId()) %></td>
            <td><%= staff.leaderFlag() ? "リーダー" : "スタッフ" %></td>
            <td>
                <form action="${pageContext.request.contextPath}/admin/staff-list"
                      method="post"
                      onsubmit="return confirm('このスタッフを削除しますか？');">
                    <input type="hidden" name="loginId"
                           value="<%= escapeHtml(staff.loginId()) %>">
                    <button type="submit">削除</button>
                </form>
            </td>
        </tr>
<%
    }
%>
    </table>
<%
}
%>

    <p>
        <a href="${pageContext.request.contextPath}/admin/staff">
            新しいスタッフを登録する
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