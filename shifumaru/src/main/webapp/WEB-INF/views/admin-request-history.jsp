<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="ja">
<head>
    <meta charset="UTF-8">
    <title>希望の変更履歴</title>
</head>
<body>
    <h1>シフマル</h1>
    <form action="${pageContext.request.contextPath}/dashboard" method="get">
    <button type="submit">管理者ホームへ戻る</button>
</form>
    <h2>希望の変更履歴</h2>

    <pre>${historyList}</pre>

    <p>
        <a href="${pageContext.request.contextPath}/admin/requests">
            希望一覧に戻る
        </a>
    </p>
</body>
</html>