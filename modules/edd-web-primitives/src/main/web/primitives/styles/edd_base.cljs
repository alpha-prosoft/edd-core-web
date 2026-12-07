(ns web.primitives.styles.edd-base
  (:require
   [goog.object :as gobj]))

(defn- negative-input [props]
  (let [theme
        (gobj/get props "theme")

        tokens
        (or (gobj/get theme "vars") theme)]
    #js {"&.EddInput-negative" #js {:color (gobj/getValueByKeys tokens "palette" "error" "main")}}))

(def theme
  {:components
   {:MuiCard
    {:styleOverrides
     {:root {:width "100%"}}}

    :MuiTabs
    {:styleOverrides
     {:root {:width "100%"}}}

    :MuiAutocomplete
    {:styleOverrides
     {:loading {:display "none"}
      :listbox {:display "grid"}}}

    :MuiInputBase
    {:styleOverrides
     {:root  negative-input
      :input {:textOverflow "ellipsis"}}}

    :MuiLink
    {:styleOverrides
     {:root {:cursor "pointer"}}}

    :MuiGrid
    {:styleOverrides
     {:root
      {"& .sun-editor"
       {"& .se-container .se-line-breaker"           {:display "none!important"}
        "& .se-container .se-line-breaker-component" {:display "none!important"}
        "& .se-wrapper .se-wrapper-inner"            {:height "100% !important"}}}}}}})
