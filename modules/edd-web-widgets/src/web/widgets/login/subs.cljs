(ns web.widgets.login.subs
  (:require
   [edd.db :as edd-db]
   [web.widgets.login.db :as db]
   [re-frame.core :as rf]
   [clojure.string :refer [blank?]]
   [web.widgets.login.utils :as utils]))

(rf/reg-sub
 :init-login-db
 (fn [db]
   (merge db db/default-db)))

(rf/reg-sub
 ::username
 (fn [db]
   (::db/username db)))

(rf/reg-sub
 ::password
 (fn [db]
   (::db/password db)))

(rf/reg-sub
 ::dialog-visible
 (fn [db]
   (or (::db/dialog-visible db) false)))

(rf/reg-sub
 ::form-type
 (fn [db]
   (::db/form-type db)))

(rf/reg-sub
 ::user-name
 (fn [db]
   (let [user (get-in db [::edd-db/user])]
     (when
      (some? user)
       (utils/decode-user-name (:id-token user))))))

(rf/reg-sub
 ::user-id
 (fn [db]
   (let [user (get-in db [::edd-db/user])]
     (when (some? user)
       (utils/decode-user-id (:id-token user))))))

(rf/reg-sub
 ::user
 (fn [db]
   (get-in db [::edd-db/user])))

(rf/reg-sub
 ::logged-in
 (fn [db]
   (let [user (get-in db [::edd-db/user])]
     (boolean (some-> user :id-token utils/decode-token-claims)))))

(rf/reg-sub
 ::confirmation-visible
 (fn [db]
   (::db/confirmation-visible db)))

(rf/reg-sub
 ::error-message-visible
 (fn [db]
   (get-in db [::db/error-message-visible] false)))

(rf/reg-sub
 ::error-message
 (fn [db]
   (get-in db [::db/error-message])))

(rf/reg-sub
 ::show-password?
 (fn [db]
   (::db/show-password? db)))

(rf/reg-sub
 ::username-invalid?
 (fn [db]
   (let [username (get-in db [::db/username] "")]
     (nil? (utils/validate-email username)))))

(rf/reg-sub
 ::password-invalid?
 (fn [db]
   (let [password (str (get-in db [::db/password]))]
     (some true? (vals (utils/validate-password password))))))

(rf/reg-sub
 ::password-invalid-explanation
 (fn [db]
   (let [password (get-in db [::db/password] "")]
     (utils/validate-password password))))

(rf/reg-sub
 ::confirmation-code-empty?
 (fn [db]
   (blank? (get-in db [::db/confirmation-code]))))

(rf/reg-sub
 ::init?
 (fn [db]
   (get-in db [::db/init?])))

(rf/reg-sub
 ::loading?
 (fn [db]
   (get-in db [::db/loading?] false)))

(rf/reg-sub
 ::resending?
 (fn [db]
   (boolean (::db/resending? db))))

(rf/reg-sub
 ::notice
 (fn [db]
   (::db/notice db)))

(rf/reg-sub
 ::register-note
 (fn [db]
   (::db/register-note db)))

(rf/reg-sub
 ::consent-documents
 (fn [db]
   (utils/consent-documents (::db/consent db) db)))

(rf/reg-sub
 ::consent-checked?
 (fn [db]
   (boolean (::db/consent-checked? db))))

(rf/reg-sub
 ::consent-accepted
 (fn [db]
   (::db/consent-accepted db)))

(rf/reg-sub
 ::announce
 (fn [db]
   (::db/announce db)))

(rf/reg-sub
 ::focus-fallback
 (fn [db]
   (::db/focus-fallback db)))

(rf/reg-sub
 ::confirmation-code
 (fn [db]
   (::db/confirmation-code db)))

(rf/reg-sub
 ::submits
 (fn [db]
   (get db ::db/submits 0)))
