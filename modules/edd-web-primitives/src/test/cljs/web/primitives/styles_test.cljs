(ns web.primitives.styles-test
  (:require [cljs.test :refer-macros [deftest is testing]]
            [goog.object :as gobj]
            ["@mui/material/styles" :refer [createTheme]]
            [web.primitives.styles :as styles]
            [web.primitives.utils.core :refer [RawThemeProvider]]))

(defn- provided-theme [props]
  (let [[_ _ provider-props]
        (RawThemeProvider props)]
    (:theme provider-props)))

(defn- primary-main [theme]
  (gobj/getValueByKeys theme "palette" "primary" "main"))

(deftest with-base-test
  (let [look
        (styles/with-base {:components {:MuiCard {:styleOverrides {:root {:borderRadius 2}}}}})]

    (testing "a look keeps the behaviour of edd-base"
      (is
       (= "100%"
          (get-in look [:components :MuiCard :styleOverrides :root :width]))))

    (testing "a look adds its own values"
      (is
       (= 2
          (get-in look [:components :MuiCard :styleOverrides :root :borderRadius]))))

    (testing "a look does not inherit the edd look"
      (is
       (nil?
        (get-in look [:components :MuiTextField]))))))

(deftest default-theme-test
  (testing "the edd look decides the input variant"
    (is
     (= "standard"
        (get-in styles/theme [:components :MuiTextField :defaultProps :variant])))))

(deftest theme-provider-test
  (testing "no theme is plain MUI"
    (is
     (= (primary-main (createTheme #js {}))
        (primary-main (provided-theme {})))))

  (testing "an empty map is no theme"
    (is
     (identical?
      (provided-theme {})
      (provided-theme {:theme {}}))))

  (testing "the edd look is a theme like any other"
    (is
     (= "#fee600"
        (primary-main (provided-theme {:theme styles/theme})))))

  (testing "a map is a look of its own"
    (is
     (= "#6d28d9"
        (primary-main (provided-theme {:theme {:palette {:primary {:main "#6d28d9"}}}})))))

  (testing "the same map resolves to the same theme"
    (is
     (identical?
      (provided-theme {:theme {:palette {:mode "dark"}}})
      (provided-theme {:theme {:palette {:mode "dark"}}}))))

  (testing "a created theme passes through"
    (let [created
          (createTheme #js {})]
      (is
       (identical?
        created
        (provided-theme {:theme created})))))

  (testing "other props reach the MUI provider"
    (let [[_ _ provider-props]
          (RawThemeProvider {:theme {} :defaultMode "dark"})]
      (is
       (= "dark"
          (:defaultMode provider-props))))))
