<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="ja">
<head>
    <meta charset="UTF-8">
    <title>シフマル スタッフ画面</title>
</head>
<body>
    <h1>シフマル</h1>
    <h2>スタッフ画面</h2>
    <p>ログイン中：${sessionScope.loginId}</p>
    <p>シフト希望を入力できます。</p>
<p><a href="${pageContext.request.contextPath}/requests">シフト希望を入力する</a></p>
<p><a href="${pageContext.request.contextPath}/schedule">確定済みシフトを見る</a></p>
    <form action="${pageContext.request.contextPath}/logout" method="post">
    <button type="submit">ログアウト</button>
	</form>
</body>
</html>