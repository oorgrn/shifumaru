<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="ja">
<head>
    <meta charset="UTF-8">
    <title>受付期間の設定</title>
</head>
<body>
    <h1>シフマル</h1>
    <form action="${pageContext.request.contextPath}/dashboard" method="get">
    <button type="submit">管理者ホームへ戻る</button>
</form>
    <h2>希望の受付期間を設定</h2>

    <form action="${pageContext.request.contextPath}/admin/periods" method="post">
        <p>
            <label for="periodStart">受付開始日</label><br>
            <input id="periodStart" name="periodStart" type="date" required>
        </p>

        <p>
            <label for="periodEnd">受付終了日</label><br>
            <input id="periodEnd" name="periodEnd" type="date" required>
        </p>

        <p>
            <label for="deadlineAt">締切日時</label><br>
            <input id="deadlineAt" name="deadlineAt" type="datetime-local" required>
        </p>

        <button type="submit">受付期間を登録</button>
    </form>
</body>
</html>