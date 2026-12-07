(ns edd.error-pages
  (:require [edd.i18n :refer [tr]]
            [web.primitives.components :refer [RawBox RawButton RawTypography]]))

(defn- error-page [code title message]
  [RawBox {:sx {:display        "flex"
                :flexDirection  "column"
                :alignItems     "center"
                :justifyContent "center"
                :minHeight      "60vh"
                :padding        4
                :textAlign      "center"}}
   [RawTypography {:component "p"
                   :sx        {:fontSize   "8rem"
                               :fontWeight 700
                               :lineHeight 1
                               :color      "text.disabled"}}
    code]
   [RawTypography {:variant   "h5"
                   :component "h1"
                   :sx        {:marginY 1}}
    title]
   [RawTypography {:sx {:color        "text.secondary"
                        :maxWidth     "28rem"
                        :marginBottom 4}}
    message]
   [RawButton {:href    "/"
               :variant "contained"}
    (tr :error :go-home)]])

(defn not-found-page
  []
  [error-page "404" (tr :error :not-found-title) (tr :error :not-found-message)])

(defn bad-request-page
  []
  [error-page "400" (tr :error :bad-request-title) (tr :error :bad-request-message)])
