<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="ja">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>シフマル ログイン</title>
    <style>
    body {
        font-family: sans-serif;
        background-color: #f3f6fa;
    }

    main {
        width: 320px;
        margin: 80px auto;
        padding: 24px;
        background-color: white;
        border-radius: 12px;
    }

    h1, h2 {
        text-align: center;
    }

    label {
        display: inline-block;
        margin-bottom: 6px;
    }

    input {
        box-sizing: border-box;
        width: 100%;
        padding: 10px;
        border: 1px solid #bbb;
        border-radius: 6px;
    }

    button {
        width: 100%;
        padding: 10px;
        color: white;
        background-color: #3478c5;
        border: none;
        border-radius: 6px;
        cursor: pointer;
    }
</style>
</head>
<body>
    <main>
        <h1>シフマル</h1>
        <h2>ログイン</h2>

        <form action="${pageContext.request.contextPath}/login" method="post"
      onsubmit="return checkLogin()">
            <p>
                <label for="loginId">ログインID</label><br>
                <input id="loginId" name="loginId" type="text">
            </p>

            <p>
                <label for="password">パスワード</label><br>
                <input id="password" name="password" type="password">
            </p>

            <button type="submit">ログイン</button>
            <p id="message"></p>
        </form>
    </main>
   	<script>
    function checkLogin() {
        const loginId = document.getElementById("loginId").value;
        const password = document.getElementById("password").value;
        const message = document.getElementById("message");

        if (loginId === "" || password === "") {
            message.textContent = "ログインIDとパスワードを入力してください。";
            return false;
        }

        return true;
    }
	</script>
</body>
</html>