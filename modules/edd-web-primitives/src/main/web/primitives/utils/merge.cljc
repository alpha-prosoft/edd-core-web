(ns web.primitives.utils.merge)

(defn deep-merge
  [& maps]
  (apply merge-with (fn [left right]
                      (if (and (map? left) (map? right))
                        (deep-merge left right)
                        right))
         maps))
