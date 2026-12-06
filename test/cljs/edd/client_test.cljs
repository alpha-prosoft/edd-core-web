(ns edd.client-test
  (:require [cljs.test :refer-macros [async deftest is testing]]
            [edd.client :as client]))

(deftest a-timeout-becomes-an-abort-signal
  (testing "a request with :timeout gets a signal for it and no :timeout"
    (let [options
          (client/fetch-options {:method :post :timeout 31000} (fn [ms] [:signal ms]))]
      (is
       (= [:signal 31000]
          (:signal options)))

      (is
       (not (contains? options :timeout)))

      (is
       (= :post
          (:method options)))))

  (testing "a request without :timeout is sent as it is"
    (is
     (= {:method :put}
        (client/fetch-options {:method :put} (fn [_] :never))))))

(deftest post-deadline-defaults-to-121-seconds
  (with-redefs [client/get-config (constantly {})]
    (is
     (= 121000
        (:signal (client/fetch-options (client/post-params {}) identity)))))

  (with-redefs [client/get-config (constantly {:post-params {:timeout 45000}})]
    (is
     (= 45000
        (:timeout (client/post-params {}))))))

(deftest the-timeout-signal-aborts-with-a-timeout-error
  (async done
         (let [signal
               (client/timeout-signal 0)]
           (is
            (false? (.-aborted signal)))

           (.addEventListener signal "abort"
                              (fn []
                                (is
                                 (= "TimeoutError"
                                    (.. signal -reason -name)))

                                (done))))))

(defn- answer
  [status body]
  #js {:status status
       :json   #(js/Promise.resolve (clj->js body))})

(defn- with-fetch
  "Runs `f` with window.fetch answering from `answers` in order (an
   js/Error rejects like a dropped connection); calls is an atom of the
   request bodies sent."
  [answers f]
  (let [original
        (.-fetch js/window)

        calls
        (atom [])

        pending
        (atom answers)

        restore
        #(set! (.-fetch js/window) original)]
    (set! (.-fetch js/window)
          (fn [_uri options]
            (swap! calls conj (.-body options))
            (let [next-answer
                  (first @pending)]
              (swap! pending rest)
              (if (instance? js/Error next-answer)
                (js/Promise.reject next-answer)
                (js/Promise.resolve next-answer)))))
    (f calls restore)))

(def ^:private query-spec
  {:service :test-svc
   :query   {:query-id :get-thing}
   :retry   {:timeout 0}})

(deftest a-dropped-deps-query-is-sent-again
  (async done
         (with-fetch [(js/Error. "Failed to fetch") (answer 200 {:result {:x 1}})]
           (fn [calls restore]
             (-> (#'client/fetch-query query-spec)
                 (.then (fn [parsed]
                          (is
                           (= {:x 1}
                              (:result parsed)))

                          (is
                           (= 2
                              (count @calls)))

                          (is
                           (apply = @calls)
                           "the retry resends the same request id")))
                 (.catch #(is false (str "the retry must succeed: " (ex-message %))))
                 (.finally #(do (restore) (done))))))))

(deftest a-5xx-deps-query-is-retried
  (async done
         (with-fetch [(answer 503 {:message "Service Unavailable"}) (answer 200 {:result {:x 2}})]
           (fn [calls restore]
             (-> (#'client/fetch-query query-spec)
                 (.then (fn [parsed]
                          (is
                           (= {:x 2}
                              (:result parsed)))

                          (is
                           (= 2
                              (count @calls)))))
                 (.catch #(is false (str "the retry must succeed: " (ex-message %))))
                 (.finally #(do (restore) (done))))))))

(deftest a-deps-query-that-answered-with-an-error-is-not-retried
  (async done
         (with-fetch [(answer 200 {:error {:message "Not allowed"}}) (answer 200 {:result {:x 3}})]
           (fn [calls restore]
             (-> (#'client/fetch-query query-spec)
                 (.then #(is false "an error answer must reject"))
                 (.catch (fn [e]
                           (is
                            (= "Query failed"
                               (ex-message e)))

                           (is
                            (= 1
                               (count @calls)))))
                 (.finally #(do (restore) (done))))))))

(deftest a-deps-query-gives-up-after-its-attempts
  (async done
         (with-fetch (repeat 5 (js/Error. "Failed to fetch"))
           (fn [calls restore]
             (-> (#'client/fetch-query (assoc query-spec :retry {:timeout 0 :attempts 1}))
                 (.then #(is false "it must give up"))
                 (.catch (fn [_]
                           (is
                            (= 2
                               (count @calls))
                            "one attempt plus one retry")))
                 (.finally #(do (restore) (done))))))))
