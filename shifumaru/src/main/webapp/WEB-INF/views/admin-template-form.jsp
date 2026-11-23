<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="ja">
<head>
    <meta charset="UTF-8">
    <title>勤務時間の設定</title>
</head>
<body>
    <h1>シフマル</h1>
    <form action="${pageContext.request.contextPath}/dashboard" method="get">
    <button type="submit">管理者ホームへ戻る</button>
</form>
    <h2>勤務時間の設定</h2>
    <h3>登録済みの勤務時間</h3>
<pre>${templateList}</pre>

    <form action="${pageContext.request.contextPath}/admin/templates"
          method="post">
        <p>
            <label for="templateType">勤務区分</label><br>
            <select id="templateType" name="templateType" required>
                <option value="FULL">通し</option>
                <option value="EARLY">早番</option>
                <option value="MIDDLE">中番</option>
                <option value="LATE">遅番</option>
            </select>
        </p>

        <p>
            <label for="startTime">開始時刻</label><br>
            <input id="startTime" name="startTime" type="time" required>
        </p>

        <p>
            <label for="endTime">終了時刻</label><br>
            <input id="endTime" name="endTime" type="time" required>
        </p>

        <button type="submit">勤務時間を保存</button>
    </form>
</body>
</html>