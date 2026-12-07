(ns edd.bootstrap-test
  (:require [clojure.test :refer [deftest is testing]]
            [edd.bootstrap :as bootstrap]))

(deftest kept-entry-test
  (testing "without --theme the project gets the empty theme"
    (is
     (true?
      (bootstrap/kept-entry? false "src/projectname/theme.cljs")))

    (is
     (false?
      (bootstrap/kept-entry? false "src/projectname/theme.cljs.edd"))))

  (testing "with --theme the project gets the edd look"
    (is
     (false?
      (bootstrap/kept-entry? true "src/projectname/theme.cljs")))

    (is
     (true?
      (bootstrap/kept-entry? true "src/projectname/theme.cljs.edd"))))

  (testing "every other file is kept"
    (is
     (true?
      (bootstrap/kept-entry? true "src/projectname/core.cljs")))))

(deftest project-file-name-test
  (testing "the edd theme lands as the project's theme"
    (is
     (= "app/src/my_app/theme.cljs"
        (bootstrap/project-file-name "my_app" "app/src/projectname/theme.cljs.edd"))))

  (testing "other files only get the project namespace"
    (is
     (= "app/src/my_app/core.cljs"
        (bootstrap/project-file-name "my_app" "app/src/projectname/core.cljs")))))
