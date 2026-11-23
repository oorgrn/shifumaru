<%@ page contentType="text/html; charset=UTF-8"
         pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="ja">
<head>
    <meta charset="UTF-8">
    <title>スタッフ登録</title>
</head>
<body>
    <h1>シフマル</h1>
    <form action="${pageContext.request.contextPath}/dashboard" method="get">
    <button type="submit">管理者ホームへ戻る</button>
</form>
    <h2>スタッフ登録</h2>

    <form action="${pageContext.request.contextPath}/admin/staff"
          method="post">
        <p>
            <label for="loginId">ログインID</label><br>
            <input id="loginId" name="loginId" type="text" required>
        </p>

        <p>
            <label for="displayName">スタッフ名</label><br>
            <input id="displayName" name="displayName" type="text" required>
        </p>

        <p>
            <label for="password">パスワード（8文字以上）</label><br>
            <input id="password" name="password" type="password"
                   minlength="8" required>
        </p>

        <button type="submit">スタッフを登録</button>
    </form>
</body>
</html>