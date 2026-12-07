(ns web.primitives.styles.edd-default)

(def palette
  {:primary   {:main  "#fee600"
               :dark  "#fed500"
               :light "#fff483"}
   :secondary {:main         "#037080"
               :dark         "#004454"
               :light        "#b3d4d8"
               :contrastText "#fff"}
   :success   {:main  "#35b37e"
               :dark  "#0b7d3e"
               :light "#c2e8d8"}
   :info      {:main  "#00c2ff"
               :dark  "#0093ff"
               :light "#b2ecff"}
   :warning   {:main  "#ff581e"
               :dark  "#ff1e03"
               :light "#ffccbb"}
   :error     {:main  "#e61e33"
               :dark  "#cf030a"
               :light "#f7bbc1"}
   :grey      {:main "#d5d5d6"
               :050  "#fbfbfb"
               :100  "#f8f8f8"
               :200  "#edeeee"
               :300  "#e9eaea"
               :400  "#d5d5d6"
               :500  "#aaabad"
               :600  "#808185"
               :700  "#55575c"
               :800  "#404247"
               :900  "#212121"}
   :Alert     {:successStandardBg "#eaf7f2"
               :successIconColor  "#47ba89"
               :errorStandardBg   "#fce8ea"
               :errorIconColor    "#e83244"
               :warningStandardBg "#fdeee8"
               :warningIconColor  "#f66732"
               :infoStandardBg    "#e5f8ff"
               :infoIconColor     "#1a4d82"}
   :grid      {:headerBg    "#f8f8f8"
               :oddRowBg    "#fbfbfb"
               :rowBorder   "#edeeee"
               :rowHover    "#edeeee"
               :rowSelected "#b3d4d8"}
   :chart     {:categorical1  "#037080"
               :categorical2  "#fed500"
               :categorical3  "#35b37e"
               :categorical4  "#0093ff"
               :categorical5  "#ff581e"
               :categorical6  "#e61e33"
               :categorical7  "#004454"
               :categorical8  "#808185"
               :categorical9  "#68a9b3"
               :categorical10 "#0b7d3e"
               :categorical11 "#55575c"}})

(defn- type-scale [size line-height weight letter-spacing]
  {:fontSize      size
   :lineHeight    line-height
   :fontWeight    weight
   :letterSpacing letter-spacing})

(def typography-variants
  {:h1        (type-scale "34px" "40px" "900!important" "0.2px")
   :h2        (type-scale "34px" "40px" "400!important" "0.2px")
   :h3        (type-scale "22px" "25px" "400!important" "0.13px")
   :h4        (type-scale "20px" "24px" "600!important" "0.1px")
   :h5        (type-scale "20px" "24px" "400!important" "0.15px")
   :h6        (type-scale "18px" "21px" "400!important" "0.1px")
   :subtitle1 (type-scale "16px" "20px" "400!important" "0.18px")
   :subtitle2 (type-scale "14px" "22px" "500!important" "0.1px")
   :body1     (type-scale "14px" "20px" "400!important" "0.16px")
   :body2     (type-scale "14px" "20px" "400!important" "0.15px")
   :caption   (type-scale "12px" "14px" "500!important" "0px")
   :overline  (type-scale "12px" "14px" "400!important" "0.16px")
   :button    (type-scale "14px" "16px" "medium" "0.3px")})

(def selected-option
  {:backgroundColor "var(--mui-palette-grey-400)!important"
   "&:hover"        {:backgroundColor "var(--mui-palette-grey-400)"}})

(def standard-variant
  {:defaultProps {:variant "standard"}})

(def secondary-color
  {:defaultProps {:color "secondary"}})

(def underline-color
  "var(--mui-palette-action-disabled)")

(def select-underline-color
  "rgba(var(--mui-palette-common-onBackgroundChannel) / var(--mui-opacity-inputUnderline))")

(def components
  {:MuiTextField        standard-variant
   :MuiSelect
   {:defaultProps   {:variant "standard"}
    :styleOverrides {:select {"&.MuiInputBase-readOnly:focus" {:backgroundColor "transparent"}}}}
   :MuiFormControl      standard-variant
   :MuiPickersTextField standard-variant

   :MuiCheckbox         secondary-color
   :MuiRadio            secondary-color

   :MuiTypography
   {:styleOverrides typography-variants}

   :MuiCard
   {:defaultProps   {:elevation 3}
    :styleOverrides {:root {:borderRadius 12}}}

   :MuiCardHeader
   {:defaultProps   {:slotProps {:title {:variant "h3"}}}
    :styleOverrides {:root   {:padding "24px 24px 0 24px"}
                     :action {:marginRight 0}}}

   :MuiCardContent
   {:styleOverrides {:root {:padding 24}}}

   :MuiFormControlLabel
   {:styleOverrides {:root {:marginLeft                 -3
                            "&:has(.MuiSwitch-root)"    {:marginRight -4}
                            "&.EddTwoValueSwitch-label" {:marginLeft  4
                                                         :marginRight -4}}}}

   :MuiInput
   {:styleOverrides {:root {"&.MuiInputBase-readOnly::after"                         {:display "none"}
                            "&.MuiInputBase-readOnly:not(.EddInput-underline)::before" {:display "none"}
                            "&.MuiInputBase-readOnly.EddInput-underline::before"     {:borderBottomColor underline-color}
                            "&.MuiInputBase-readOnly:hover:not(.Mui-disabled, .Mui-error)::before"
                            {:borderBottom (str "1px solid " underline-color)}
                            "&.MuiSelect-root.MuiInputBase-readOnly.EddInput-underline::before"
                            {:borderBottomColor select-underline-color}
                            "&.MuiSelect-root.MuiInputBase-readOnly:hover:not(.Mui-disabled, .Mui-error)::before"
                            {:borderBottom (str "1px solid " select-underline-color)}
                            "&.MuiInputBase-readOnly .MuiSelect-icon"                {:display "none"}}}}

   :MuiIconButton
   {:styleOverrides {:root      {:padding         12
                                 :color           "inherit"
                                 "&.Mui-disabled" {:opacity 0.5}}
                     :sizeSmall {:padding 10}}}

   :MuiButton
   {:styleOverrides {:root      {:borderRadius  8
                                 :color         "inherit"
                                 :textTransform "none"
                                 :minWidth      "8rem"}
                     :contained {:colorInterpolation "none"}
                     :outlined  {:border "solid 1px var(--mui-palette-grey-800)"}}
    :variants       [{:props {:variant "contained" :color "secondary"}
                      :style {:color "var(--mui-palette-secondary-contrastText)"}}
                     {:props {:variant "text" :color "secondary"}
                      :style {:color "var(--mui-palette-secondary-main)"}}]}

   :MuiFab
   {:defaultProps   {:color "primary"}
    :styleOverrides {:extended {:gap 5}}}

   :MuiToggleButton
   {:styleOverrides {:root {:borderRadius 8
                            :padding      1}}}

   :MuiToolbar
   {:styleOverrides {:regular {:minHeight 100
                               :height    100}
                     :gutters {:padding                    "0 2rem"
                               "@media (min-width: 600px)" {:padding "0 2rem"}}}}

   :MuiAppBar
   {:styleOverrides {:positionFixed {:marginLeft "2rem"}}}

   :MuiAccordion
   {:styleOverrides {:root {"&::before" {:opacity 0}}}}

   :MuiAccordionSummary
   {:styleOverrides {:root    {:transition      "unset"
                               :padding         0
                               :minHeight       0
                               "&.Mui-expanded" {:minHeight 0}
                               "&:hover"        {:cursor "auto!important"}}
                     :content {:transition      "unset"
                               "&.Mui-expanded" {:margin "12px 0"}}}}

   :MuiAutocomplete
   {:styleOverrides {:option {"&[aria-selected=\"true\"]" selected-option}}}

   :MuiMenuItem
   {:styleOverrides {:root {"&.Mui-selected" selected-option}}}

   :MuiGrid
   {:styleOverrides {:root {"& .sun-editor"
                            {:borderBottom   "none"
                             "& .se-toolbar" {:backgroundColor "var(--mui-palette-background-paper)"}}}}}

   :MuiDivider
   {:styleOverrides {:root {:height 1.1}}}

   :MuiTabs
   {:styleOverrides {:indicator {:height 4}}}

   :MuiTab
   {:styleOverrides {:root {:minWidth        160
                            "&.Mui-selected" {:color "inherit"}}}}

   :MuiAlert
   {:styleOverrides {:root    {:width "100%"}
                     :message {:width "100%"}}}

   :MuiDialogTitle
   {:styleOverrides {:root {:padding "24px 24px 8px 24px"}}}

   :MuiDialogContent
   {:styleOverrides {:root {:padding "8px 24px 24px 24px"}}}

   :MuiDialogActions
   {:styleOverrides {:root {:padding "8px 24px 24px 24px"}}}

   :MuiFormLabel
   {:styleOverrides {:root {"&.Mui-focused"           {:color "var(--mui-palette-text-secondary)"}
                            "&.Mui-error.Mui-focused" {:color "var(--mui-palette-error-main)"}}}}

   :EddTwoValueSwitch
   {:styleOverrides {:root {"& .MuiSwitch-switchBase"                                {:color "var(--mui-palette-secondary-main)"}
                            "& .MuiSwitch-switchBase.Mui-checked"                    {:color "var(--mui-palette-secondary-main)"}
                            "& .MuiSwitch-switchBase + .MuiSwitch-track"             {:backgroundColor "var(--mui-palette-secondary-light)"
                                                                                      :opacity         1}
                            "& .MuiSwitch-switchBase.Mui-checked + .MuiSwitch-track" {:backgroundColor "var(--mui-palette-secondary-light)"
                                                                                      :opacity         1}}}}

   :EddTimerProgress    secondary-color

   :EddAccordion
   {:defaultProps   {:elevation 0}
    :styleOverrides {:root {"& .MuiAccordionDetails-root" {:padding 0}}}}

   :EddTextEditorSaveButton
   {:defaultProps   {:variant "outlined"}
    :styleOverrides {:root {:height "2rem"}}}

   :EddTextEditorDiscardButton
   {:styleOverrides {:root {:height "2rem"}}}

   :EddPageFrameAppBar  secondary-color

   :EddChoiceButton
   {:defaultProps   {:variant "contained"}
    :styleOverrides {:root {:width                                    112
                            :height                                   32
                            :borderRadius                             16
                            :boxShadow                                "none"
                            "&:hover, &:active, &.Mui-focusVisible" {:boxShadow "none"}}}}})

(def theme
  {:cssVariables true
   :palette      palette
   :components   components})
