(ns web.widgets.login.events-test
  (:require [cljs.test :refer-macros [deftest is testing]]
            [web.widgets.login.db :as db]
            [web.widgets.login.events :as events]))

(deftest the-form-is-sent-with-what-its-fields-hold
  (testing "values filled a moment ago (autofill) are taken and the step goes out"
    (let [result
          (events/submit-form {:db {::db/username "" ::db/password ""}}
                              [::events/submit-form :login {:username " Someone@Example.com "
                                                            :password "Passw0rd-x"
                                                            :code     nil}])]
      (is
       (= [[:dispatch [::events/do-login]]]
          (:fx result)))

      (is
       (= [" Someone@Example.com " "Passw0rd-x" true]
          [(get-in result [:db ::db/username])
           (get-in result [:db ::db/password])
           (get-in result [:db ::db/loading?])]))))

  (testing "a missing value is said instead of sending"
    (let [result
          (events/submit-form {:db {}} [::events/submit-form :login {:username "someone@example.com" :password ""}])]
      (is
       (nil?
        (:fx result)))

      (is
       (= [true :enter-password]
          [(get-in result [:db ::db/error-message-visible])
           (get-in result [:db ::db/error-message])]))))

  (testing "nothing goes out while a request is under way"
    (is
     (= {}
        (events/submit-form {:db {::db/loading? true}}
                            [::events/submit-form :login {:username "someone@example.com" :password "x"}])))))

(deftest a-reset-answers-every-address-the-same
  (let [asked
        (:db (events/reset-asked {:db {::db/form-type :forgot-password ::db/username "a@example.com"}} nil))

        known
        (events/reset-code-sent asked nil)

        unknown
        (events/reset-code-refused asked [::events/reset-code-refused {:type    "UserNotFoundException"
                                                                       :message :invalid-credentials}])]
    (testing "the address step stays busy until Cognito answered"
      (is
       (= [:forgot-password true]
          [(::db/form-type asked) (::db/loading? asked)])))

    (testing "a known and an unknown address lead to the same code step with the same notice"
      (is
       (= known
          unknown))

      (is
       (= [:confirm-password-reset :reset-code-sent false]
          [(::db/form-type known) (::db/notice known) (::db/error-message-visible known)])))

    (testing "a network failure keeps the address step"
      (let [offline
            (events/reset-code-refused asked [::events/reset-code-refused {:type "NetworkError" :message :network-error}])]
        (is
         (= [:forgot-password :network-error false]
            [(::db/form-type offline) (::db/error-message offline) (::db/loading? offline)]))))))

(deftest resend-asks-for-the-code-of-the-step
  (testing "the reset step asks for a new reset code"
    (is
     (= :amplify-forgot-password
        (ffirst (:fx (events/resend-code {:db {::db/form-type :confirm-password-reset}} nil))))))

  (testing "the sign-up confirmation asks for a new confirmation code"
    (is
     (= :amplify-resend-confirmation-code
        (ffirst (:fx (events/resend-code {:db {::db/form-type :confirm-login}} nil))))))

  (testing "the button is busy, then says a new code is on its way"
    (let [busy
          (:db (events/resend-code {:db {::db/form-type :confirm-password-reset}} nil))

          done
          (events/code-resent busy nil)]
      (is
       (true?
        (::db/resending? busy)))

      (is
       (= [false :code-resent]
          [(::db/resending? done) (::db/notice done)])))))

(deftest the-last-email-that-logged-in-is-offered
  (testing "it is read when the dialog opens and fills an empty field"
    (is
     (= "someone@example.com"
        (get-in (events/open-dialog {:db {} :remembered-email "someone@example.com"} [::events/open-dialog :login])
                [:db ::db/username]))))

  (testing "it never overwrites what is typed"
    (is
     (= "typed@example.com"
        (get-in (events/open-dialog {:db {::db/username "typed@example.com"} :remembered-email "someone@example.com"}
                                    [::events/open-dialog :login])
                [:db ::db/username]))))

  (testing "switched off, nothing is filled in"
    (is
     (= ""
        (get-in (events/open-dialog {:db {::db/username "" ::db/remember-email? false} :remembered-email "someone@example.com"}
                                    [::events/open-dialog :login])
                [:db ::db/username]))))

  (testing "a successful login remembers the address as it was sent"
    (is
     (= [::events/remember-email "someone@example.com"]
        (first (:fx (events/login-succeeded {:db {::db/username " Someone@Example.com "}} [::events/login-succeeded {}]))))))

  (testing "switched off, a login remembers nothing"
    (is
     (nil?
      (first (:fx (events/login-succeeded {:db {::db/username "someone@example.com" ::db/remember-email? false}}
                                          [::events/login-succeeded {}])))))))

(deftest options-have-defaults
  (let [db
        (:db (events/init {:db {}} [::events/init {}]))]
    (is
     (= [true nil nil nil [1000 3000] nil]
        [(::db/remember-email? db) (::db/register-note db) (::db/translations db) (::db/announce db)
         (::db/retry-delays db) (::db/region db)]))))

(deftest every-cognito-request-says-how-it-is-sent
  (let [db
        (:db (events/init {:db {::db/username "someone@example.com" ::db/form-type :confirm-password-reset}}
                          [::events/init {:retry-delays [] :region "eu-central-1"}]))

        requests
        (for [fx [(events/reset-asked {:db db} nil)
                  (events/resend-code {:db db} nil)]]
          (second (first (:fx fx))))]
    (is
     (= [[[] "eu-central-1"] [[] "eu-central-1"]]
        (mapv (juxt :retry-delays :region) requests))))

  (testing "without init the default delays are used"
    (is
     (= [1000 3000]
        (:retry-delays (events/cognito-request {} {}))))))

(def ^:private documents
  [{:href "/terms" :label "terms (AGB)"}
   {:href "/privacy" :label "privacy policy"}])

(def ^:private sign-up-values
  {:username "someone@example.com" :password "Passw0rd-x"})

(defn- sign-up
  "Sends the sign-up form of a widget with `options` and the checkbox at `consent`, then the step it dispatches."
  [options consent]
  (let [configured
        (:db (events/init {:db {}} [::events/init options]))

        submitted
        (events/submit-form {:db configured}
                            [::events/submit-form :register (assoc sign-up-values :consent consent)])]
    (if (= [[:dispatch [::events/do-register]]] (:fx submitted))
      (events/register {:db (:db submitted) :now "2026-12-02T10:00:00.000Z"} nil)
      submitted)))

(defn- sign-up-requests
  [result]
  (filter #(= :amplify-register (first %)) (:fx result)))

(deftest a-sign-up-needs-the-consent-the-app-asks-for
  (testing "unticked, nothing goes to Cognito and the checkbox gets the error"
    (let [result
          (sign-up {:consent {:documents documents}} false)]
      (is
       (empty?
        (sign-up-requests result)))

      (is
       (= [true :accept-consent]
          [(get-in result [:db ::db/error-message-visible])
           (get-in result [:db ::db/error-message])]))))

  (testing "a sign-up sent around the form is refused as well"
    (let [result
          (events/register {:db {::db/consent {:documents documents}} :now "2026-12-02T10:00:00.000Z"} nil)]
      (is
       (empty?
        (sign-up-requests result)))

      (is
       (= :accept-consent
          (get-in result [:db ::db/error-message])))))

  (testing "ticked, the sign-up goes out once with the acceptance as metadata"
    (let [result
          (sign-up {:consent {:documents documents}} true)]
      (is
       (= 1
          (count (sign-up-requests result))))

      (is
       (= {"consent-accepted-at" "2026-12-02T10:00:00.000Z"
           "consent-documents"   "/terms,/privacy"}
          (:client-metadata (second (first (sign-up-requests result)))))))))

(deftest documents-can-follow-the-app-db
  (let [consent
        {:documents (fn [db]
                      [{:href (:terms db) :label "terms"}
                       {:href (:privacy db) :label "privacy policy"}])}]
    (testing "a document without a link is not asked for"
      (is
       (= [{:href "/terms" :label "terms"}]
          (events/consent-documents {::db/consent consent :terms "/terms"}))))

    (testing "with no document left the sign-up is as without consent"
      (is
       (false?
        (events/consent-missing? {::db/consent consent}))))))

(deftest an-accepted-sign-up-is-told-and-kept
  (let [told
        (atom [])

        sent
        (sign-up {:consent {:documents documents :on-accepted #(swap! told conj %)}} true)

        created
        (events/register-succeeded {:db (:db sent)} [::events/register-success {:UserConfirmed false}])

        acceptance
        {:email       "someone@example.com"
         :accepted-at "2026-12-02T10:00:00.000Z"
         :documents   documents}]
    (doseq [[effect [on-accepted accepted]] (:fx created)
            :when                           (= ::events/consent-accepted effect)]
      (on-accepted accepted))

    (testing "the app's hook gets the documents and the time, once"
      (is
       (= [acceptance]
          @told)))

    (testing "it stays for the app through the confirmation and the first login"
      (let [logged-in
            (:db (events/login-succeeded {:db (:db created)} [::events/login-succeeded {}]))]
        (is
         (= [:confirm-login acceptance]
            [(get-in created [:db ::db/form-type]) (::db/consent-accepted logged-in)]))

        (is
         (false?
          (::db/consent-checked? logged-in)))))

    (testing "nothing is kept before Cognito created the account"
      (is
       (nil?
        (::db/consent-accepted (:db sent)))))))

(deftest without-consent-a-sign-up-is-as-before
  (let [result
        (sign-up {} nil)]
    (is
     (= [[:amplify-register {:username     "someone@example.com"
                             :password     "Passw0rd-x"
                             :on-success   [::events/register-success]
                             :on-failure   [::events/register-failed]
                             :retry-delays [1000 3000]
                             :region       nil}]]
        (:fx result)))

    (is
     (= [nil]
        (:fx (events/register-succeeded {:db (:db result)} [::events/register-success {:UserConfirmed false}]))))

    (is
     (nil?
      (::db/consent-accepted (:db (events/register-succeeded {:db (:db result)}
                                                             [::events/register-success {:UserConfirmed false}])))))))
