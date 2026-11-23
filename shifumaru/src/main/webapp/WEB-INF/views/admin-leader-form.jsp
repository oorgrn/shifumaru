<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="ja">
<head>
    <meta charset="UTF-8">
    <title>リーダー資格の設定</title>
</head>
<body>
    <h1>シフマル</h1>
    <form action="${pageContext.request.contextPath}/dashboard" method="get">
    <button type="submit">管理者ホームへ戻る</button>
</form>
    <h2>リーダー資格を設定</h2>

    <form action="${pageContext.request.contextPath}/admin/staff/leader"
          method="post">
        <p>
            <label for="loginId">スタッフのログインID</label><br>
            <input id="loginId" name="loginId" type="text" required>
        </p>

        <p>
            <label for="leader">リーダー資格</label><br>
            <select id="leader" name="leader" required>
                <option value="true">付ける</option>
                <option value="false">外す</option>
            </select>
        </p>

        <button type="submit">設定を保存</button>
    </form>
</body>
</html>