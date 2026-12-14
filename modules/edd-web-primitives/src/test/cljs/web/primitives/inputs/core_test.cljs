(ns web.primitives.inputs.core-test
  (:require [clojure.test :refer [deftest is]]
            [web.primitives.inputs.core :as inputs]))

(deftest a-field-nobody-types-in-shows-the-owners-value
  (is
   (= "abc"
      (inputs/shown-text nil "abc"))))

(deftest keys-typed-while-the-owner-catches-up-are-kept
  (let [typing
        (inputs/typed (inputs/typed (inputs/typed nil "" "a") "" "ab") "a" "abc")]

    (is
     (= "abc"
        (inputs/shown-text typing ""))
     "the owner still has the text before the keys")

    (is
     (= "abc"
        (inputs/shown-text typing "ab"))
     "the owner has an earlier key")

    (is
     (= "abc"
        (inputs/shown-text typing "abc")))))

(deftest the-owners-own-change-wins
  (let [typing
        (inputs/typed nil "" "a")]

    (is
     (= "A"
        (inputs/shown-text typing "A"))
     "a value the field never reported is the owner's")))
