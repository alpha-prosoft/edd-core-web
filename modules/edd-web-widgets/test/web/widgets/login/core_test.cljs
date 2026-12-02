(ns web.widgets.login.core-test
  (:require [cljs.test :refer-macros [deftest is async]]
            [web.widgets.login.core :as core]))

(defn- reply
  [answer]
  (if (= :network answer)
    (js/Promise.reject (js/TypeError. "Failed to fetch"))
    (let [[status body]
          answer]
      (js/Promise.resolve (js/Response. (.stringify js/JSON (clj->js body)) #js {:status status})))))

(defn- send-with!
  "Sends a request to a Cognito that gives `answers` in turn and calls `check` with the URLs fetched, the outcome and
   the milliseconds it took."
  [answers delays done check]
  (let [original
        (.-fetch js/window)

        calls
        (atom [])

        started
        (js/Date.now)

        finish
        (fn [outcome]
          (set! (.-fetch js/window) original)
          (check @calls outcome (- (js/Date.now) started))
          (done))]
    (set! (.-fetch js/window)
          (fn [url _]
            (let [seen
                  (swap! calls conj url)]
              (reply (nth answers (dec (count seen)) (last answers))))))
    (core/send! {:url          "https://cognito-idp.eu-central-1.amazonaws.com"
                 :target       "InitiateAuth"
                 :body         {}
                 :retry-delays delays
                 :on-answer    #(finish [:answer (js->clj % :keywordize-keys true)])
                 :on-failure   #(finish [:failure %])})))

(deftest a-request-that-does-not-reach-cognito-is-sent-again
  (async done
         (send-with! [:network :network [200 {:ok true}]]
                     [30 60]
                     done
                     (fn [calls outcome elapsed]
                       (is
                        (= 3
                           (count calls)))

                       (is
                        (= [:answer {:ok true}]
                           outcome))

                       (is
                        (<= 90
                            elapsed))))))

(deftest after-the-last-retry-the-dialog-hears-of-it
  (async done
         (send-with! [:network]
                     [1 1]
                     done
                     (fn [calls outcome _]
                       (is
                        (= 3
                           (count calls)))

                       (is
                        (= [:failure core/network-error]
                           outcome))))))

(deftest a-refusal-of-cognito-is-not-sent-again
  (async done
         (send-with! [[400 {:__type "NotAuthorizedException" :message "Incorrect username or password."}]]
                     [1 1]
                     done
                     (fn [calls outcome _]
                       (is
                        (= 1
                           (count calls)))

                       (is
                        (= [:failure {:message :invalid-credentials :type "NotAuthorizedException"}]
                           outcome))))))

(deftest a-server-error-of-cognito-is-an-answer-too
  (async done
         (send-with! [[500 {:__type "InternalErrorException" :message "Internal"}]]
                     [1 1]
                     done
                     (fn [calls outcome _]
                       (is
                        (= 1
                           (count calls)))

                       (is
                        (= [:failure {:message :unknown-error :type "InternalErrorException"}]
                           outcome))))))

(deftest no-delays-no-retry
  (async done
         (send-with! [:network]
                     []
                     done
                     (fn [calls outcome _]
                       (is
                        (= 1
                           (count calls)))

                       (is
                        (= [:failure core/network-error]
                           outcome))))))

(deftest the-region-comes-from-the-pool-id-unless-given
  (is
   (= "eu-central-1"
      (core/cognito-region nil "eu-central-1_AbC123")))

  (is
   (= "us-east-1"
      (core/cognito-region "us-east-1" "eu-central-1_AbC123")))

  (is
   (= "eu-west-1"
      (core/cognito-region nil nil)))

  (is
   (= "https://cognito-idp.eu-central-1.amazonaws.com"
      (core/cognito-url "eu-central-1"))))

(def ^:private id-token
  (str "eyJhbGciOiJub25lIn0."
       (js/btoa (.stringify js/JSON #js {:email "user@example.com" :sub "user"}))
       ".signature"))

(defn- refresh-with!
  "Refreshes the session against a Cognito that gives `answers` in turn and
   calls `check` with the URLs fetched and the outcome."
  [answers delays done check]
  (let [original
        (.-fetch js/window)

        calls
        (atom [])

        finish
        (fn [outcome]
          (set! (.-fetch js/window) original)
          (check @calls outcome)
          (done))]
    (set! (.-fetch js/window)
          (fn [url _]
            (let [seen
                  (swap! calls conj url)]
              (reply (nth answers (dec (count seen)) (last answers))))))
    (core/refresh-session! {:url          "https://auth.example.com/oauth2/token"
                            :body         "grant_type=refresh_token"
                            :retry-delays delays
                            :on-token     #(finish [:token %])
                            :on-lost      #(finish [:lost])})))

(deftest an-unreachable-token-endpoint-is-asked-again
  (async done
         (refresh-with! [:network :network [200 {:id_token id-token}]]
                        [1 1]
                        done
                        (fn [calls outcome]
                          (is
                           (= 3
                              (count calls)))

                          (is
                           (= [:token id-token]
                              outcome))))))

(deftest a-session-that-stays-unreachable-is-lost
  (async done
         (refresh-with! [:network]
                        [1 1]
                        done
                        (fn [calls outcome]
                          (is
                           (= 3
                              (count calls)))

                          (is
                           (= [:lost]
                              outcome))))))

(deftest a-refused-refresh-token-is-not-sent-again
  (async done
         (refresh-with! [[400 {:error "invalid_grant"}]]
                        [1 1]
                        done
                        (fn [calls outcome]
                          (is
                           (= 1
                              (count calls)))

                          (is
                           (= [:lost]
                              outcome))))))

(deftest an-answer-without-a-valid-token-loses-the-session
  (async done
         (refresh-with! [[200 {:id_token "not-a-jwt"}]]
                        [1 1]
                        done
                        (fn [_ outcome]
                          (is
                           (= [:lost]
                              outcome))))))

(deftest a-sign-up-carries-its-metadata
  (is
   (= {"consent-accepted-at" "2026-12-02T10:00:00.000Z"}
      (:ClientMetadata (core/sign-up-body "client" {:username        " Someone@Example.com "
                                                    :password        "Passw0rd-x"
                                                    :client-metadata {"consent-accepted-at" "2026-12-02T10:00:00.000Z"}}))))

  (is
   (= {:ClientId       "client"
       :Username       "someone@example.com"
       :Password       "Passw0rd-x"
       :UserAttributes [{:Name "email" :Value "someone@example.com"}]}
      (core/sign-up-body "client" {:username " Someone@Example.com " :password "Passw0rd-x"}))))
