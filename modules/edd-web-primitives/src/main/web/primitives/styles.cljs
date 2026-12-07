(ns web.primitives.styles
  (:require
   [web.primitives.styles.edd-base :as edd-base]
   [web.primitives.styles.edd-default :as edd-default]
   [web.primitives.utils.merge :refer [deep-merge]]))

(defn with-base [look]
  (deep-merge edd-base/theme look))

(def theme
  (with-base edd-default/theme))
