# シフマル

シフト希望の提出から勤務表の作成・公開までを管理するWebアプリです。
スタッフと管理者が、それぞれの役割に応じてシフト業務を行えるように開発しています。

## 主な機能

- スタッフ・管理者のログイン
- スタッフ情報の登録と管理
- シフト希望の受付期間設定
- スタッフによる勤務希望の提出
- 日付・時間帯ごとの必要人数の設定
- スタッフ希望をもとにしたシフト案の作成
- 人員不足の確認
- シフト案の調整、確定、スタッフへの公開
- スタッフによる確定済みシフトの確認

## 画面

- スタッフ・管理者のログイン

<img width="311" height="338" alt="スクリーンショット 2026-11-24 133236" src="https://github.com/user-attachments/assets/c6bda8d9-2c49-4da2-955b-459b56debb92" />


- 管理者画面

<img width="274" height="410" alt="スクリーンショット 2026-11-23 172125" src="https://github.com/user-attachments/assets/4c06cd86-2499-4e85-8be3-a51c2c9efc7f" />


- スタッフ画面

<img width="223" height="245" alt="スクリーンショット 2026-11-23 172310" src="https://github.com/user-attachments/assets/b2aad632-e693-4878-adb8-dcb505ee4200" />


- スタッフ情報の登録と管理

<img width="182" height="230" alt="スクリーンショット 2026-11-24 134247" src="https://github.com/user-attachments/assets/24c9d513-665e-4ce3-aad1-0dab96fe4364" />
<img width="295" height="317" alt="スクリーンショット 2026-11-23 171803" src="https://github.com/user-attachments/assets/c0c31094-3e32-44ed-9a75-c4e7b153b1f3" />


- シフト希望の受付期間設定

<img width="247" height="224" alt="スクリーンショット 2026-11-23 172013" src="https://github.com/user-attachments/assets/c2b2b027-2f16-41a3-bba7-c1349a8f1264" />


- スタッフによる勤務希望の提出

<img width="389" height="370" alt="スクリーンショット 2026-11-23 191205" src="https://github.com/user-attachments/assets/6cd07b5f-2f78-4678-a259-612c3bfc6a6e" />


- 日付・時間帯ごとの必要人数の設定

<img width="552" height="403" alt="スクリーンショット 2026-11-23 171520" src="https://github.com/user-attachments/assets/ab955dbb-e6b7-4d0d-8b93-aa7a57758b43" />


- スタッフ希望をもとにしたシフト案の作成、人員不足の確認、スタッフへの公開

<img width="904" height="434" alt="スクリーンショット 2026-11-24 151149" src="https://github.com/user-attachments/assets/d464bc9f-22fa-4f6c-b2f8-533014015d07" />
<img width="902" height="392" alt="スクリーンショット 2026-11-24 151221" src="https://github.com/user-attachments/assets/a04d5911-061b-4bfa-abb5-786601fe5ee2" />


## 設計図

<img width="2440" height="2596" alt="mermaid-diagram (1)" src="https://github.com/user-attachments/assets/9f0b939d-daa0-4f81-a262-da2bccd68984" />

## 使用技術

- Java 21
- Jakarta Servlet / JSP
- Apache Tomcat 11
- Maven
- H2 Database
- HTML / CSS / JavaScript

## 起動方法

1. JDK 21、Eclipse、Apache Tomcat 11を用意します。
2. Eclipseで `pom.xml` を含むMavenプロジェクトを読み込みます。
3. プロジェクトをTomcat 11で実行します。
4. ブラウザーで `http://localhost:8080/shifumaru/` を開きます。

## データベース

開発環境ではH2 Databaseを使用します。データベースは実行するパソコン内に保存されます。

## 開発状況

個人開発として、シフト希望の管理と勤務表作成機能を開発しています。
